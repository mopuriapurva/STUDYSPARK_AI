package com.studyspark.controller;

import com.studyspark.entity.Note;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.NoteRepository;
import com.studyspark.security.SecurityUtils;
import com.studyspark.service.GamificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteRepository noteRepository;
    private final GamificationService gamificationService;

    public NoteController(NoteRepository noteRepository, GamificationService gamificationService) {
        this.noteRepository = noteRepository;
        this.gamificationService = gamificationService;
    }

    public record NoteRequest(
            @NotBlank(message = "Note title is required") String title,
            String content,
            Long subjectId,
            Boolean isPinned,
            String noteType,
            String tags,
            Long attachmentId
    ) {}

    @GetMapping
    public ResponseEntity<List<Note>> list(
            @RequestParam(required = false) Boolean pinned,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) String search) {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Note> notes = noteRepository.findByUserIdOrderByIsPinnedDescUpdatedAtDesc(userId).stream()
                .filter(n -> pinned == null || (pinned ? n.getIsPinned() == 1 : n.getIsPinned() == 0))
                .filter(n -> subjectId == null || subjectId.equals(n.getSubjectId()))
                .filter(n -> search == null || search.isBlank()
                        || n.getTitle().toLowerCase().contains(search.toLowerCase())
                        || n.getContent().toLowerCase().contains(search.toLowerCase())
                        || (n.getTags() != null && n.getTags().toLowerCase().contains(search.toLowerCase())))
                .toList();
        return ResponseEntity.ok(notes);
    }

    @PostMapping
    public ResponseEntity<Note> create(@Valid @RequestBody NoteRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Note n = new Note();
        n.setUserId(userId);
        applyRequest(n, req);
        n = noteRepository.save(n);
        gamificationService.recordActivity(userId, 0, 0, 15);
        return ResponseEntity.status(HttpStatus.CREATED).body(n);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Note> get(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Note n = noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found"));
        return ResponseEntity.ok(n);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Note> update(@PathVariable Long id, @Valid @RequestBody NoteRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Note n = noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found"));
        applyRequest(n, req);
        return ResponseEntity.ok(noteRepository.save(n));
    }

    @PatchMapping("/{id}/pin")
    public ResponseEntity<Note> togglePin(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Note n = noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found"));
        n.setIsPinned(n.getIsPinned() == 1 ? 0 : 1);
        return ResponseEntity.ok(noteRepository.save(n));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Note n = noteRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found"));
        noteRepository.delete(n);
        return ResponseEntity.ok(Map.of("message", "Note deleted"));
    }

    private void applyRequest(Note n, NoteRequest req) {
        n.setTitle(req.title().trim());
        n.setContent(req.content() != null ? req.content() : "");
        n.setSubjectId(req.subjectId());
        n.setIsPinned(Boolean.TRUE.equals(req.isPinned()) ? 1 : 0);
        n.setNoteType(req.noteType() != null ? req.noteType().toUpperCase() : "TEXT");
        n.setTags(req.tags());
        n.setAttachmentId(req.attachmentId());
    }
}
