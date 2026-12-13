package com.studyspark.controller;

import com.studyspark.entity.UploadedDocument;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.UploadedDocumentRepository;
import com.studyspark.security.SecurityUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "application/pdf", "image/png", "image/jpeg", "image/webp", "text/plain"
    );

    private final UploadedDocumentRepository documentRepository;
    private final Path uploadDir;

    public FileController(
            UploadedDocumentRepository documentRepository,
            @Value("${studyspark.storage.upload-dir}") String uploadDirStr) throws IOException {
        this.documentRepository = documentRepository;
        this.uploadDir = Paths.get(uploadDirStr).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    @GetMapping
    public ResponseEntity<List<UploadedDocument>> list() {
        return ResponseEntity.ok(documentRepository.findByUserIdOrderByCreatedAtDesc(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadedDocument> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "subjectId", required = false) Long subjectId) throws IOException {
        Long userId = SecurityUtils.getCurrentUserId();
        if (file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded file is empty");
        }
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file type: " + contentType);
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String safeFileName = UUID.randomUUID() + "_" + originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path target = uploadDir.resolve(safeFileName);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        String extractedText = null;
        int pageCount = 0;

        if ("application/pdf".equals(contentType)) {
            try (PDDocument pdf = Loader.loadPDF(target.toFile())) {
                pageCount = pdf.getNumberOfPages();
                PDFTextStripper stripper = new PDFTextStripper();
                StringBuilder sb = new StringBuilder();
                for (int p = 1; p <= pageCount; p++) {
                    stripper.setStartPage(p);
                    stripper.setEndPage(p);
                    sb.append("\n[Page ").append(p).append("]\n");
                    sb.append(stripper.getText(pdf));
                }
                extractedText = sb.toString();
            } catch (Exception e) {
                extractedText = "";
            }
        } else if ("text/plain".equals(contentType)) {
            extractedText = Files.readString(target);
        }

        UploadedDocument doc = new UploadedDocument();
        doc.setUserId(userId);
        doc.setSubjectId(subjectId);
        doc.setFileName(safeFileName);
        doc.setOriginalName(originalName);
        doc.setFilePath(target.toString());
        doc.setContentType(contentType);
        doc.setFileSize(file.getSize());
        doc.setExtractedText(extractedText);
        doc.setPageCount(pageCount);

        return ResponseEntity.status(HttpStatus.CREATED).body(documentRepository.save(doc));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) throws IOException {
        UploadedDocument doc = documentRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
        Path path = Paths.get(doc.getFilePath());
        Resource resource = new UrlResource(path.toUri());
        if (!resource.exists()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File not found on disk");
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(doc.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + doc.getOriginalName() + "\"")
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) throws IOException {
        UploadedDocument doc = documentRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
        Files.deleteIfExists(Paths.get(doc.getFilePath()));
        documentRepository.delete(doc);
        return ResponseEntity.ok(Map.of("message", "Document deleted"));
    }
}
