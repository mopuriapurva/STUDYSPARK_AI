package com.studyspark.controller;

import com.studyspark.entity.AcademicRecord;
import com.studyspark.entity.Exam;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.AcademicRecordRepository;
import com.studyspark.repository.ExamRepository;
import com.studyspark.security.SecurityUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/academics")
public class AcademicController {

    private final AcademicRecordRepository recordRepository;
    private final ExamRepository examRepository;

    public AcademicController(AcademicRecordRepository recordRepository, ExamRepository examRepository) {
        this.recordRepository = recordRepository;
        this.examRepository = examRepository;
    }

    public record AcademicRecordRequest(
            Long subjectId,
            @NotBlank(message = "Title is required") String title,
            String assessmentType,
            @NotNull(message = "Score is required") Double score,
            @NotNull(message = "Max score is required") Double maxScore,
            String recordedDate
    ) {}

    public record ExamRequest(
            @NotBlank(message = "Exam title is required") String title,
            @NotBlank(message = "Exam date is required") String examDate,
            String description,
            Integer readinessPercent
    ) {}

    @GetMapping("/records")
    public ResponseEntity<List<AcademicRecord>> listRecords() {
        return ResponseEntity.ok(recordRepository.findByUserIdOrderByRecordedDateDesc(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/records")
    public ResponseEntity<AcademicRecord> createRecord(@Valid @RequestBody AcademicRecordRequest req) {
        AcademicRecord r = new AcademicRecord();
        r.setUserId(SecurityUtils.getCurrentUserId());
        r.setSubjectId(req.subjectId());
        r.setTitle(req.title().trim());
        r.setAssessmentType(req.assessmentType() != null ? req.assessmentType().toUpperCase() : "EXAM");
        r.setScore(req.score());
        r.setMaxScore(req.maxScore() > 0 ? req.maxScore() : 100.0);
        r.setPercentage(Math.round((r.getScore() * 10000.0 / r.getMaxScore())) / 100.0);
        r.setRecordedDate(req.recordedDate() != null ? req.recordedDate() : LocalDate.now().toString());
        return ResponseEntity.status(HttpStatus.CREATED).body(recordRepository.save(r));
    }

    @DeleteMapping("/records/{id}")
    public ResponseEntity<Map<String, String>> deleteRecord(@PathVariable Long id) {
        AcademicRecord r = recordRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Record not found"));
        recordRepository.delete(r);
        return ResponseEntity.ok(Map.of("message", "Record deleted"));
    }

    @GetMapping("/exams")
    public ResponseEntity<List<Exam>> listExams() {
        return ResponseEntity.ok(examRepository.findByUserIdOrderByExamDateAsc(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping("/exams")
    public ResponseEntity<Exam> createExam(@Valid @RequestBody ExamRequest req) {
        Exam e = new Exam();
        e.setUserId(SecurityUtils.getCurrentUserId());
        e.setTitle(req.title().trim());
        e.setExamDate(req.examDate());
        e.setDescription(req.description());
        e.setReadinessPercent(req.readinessPercent() != null ? Math.max(0, Math.min(100, req.readinessPercent())) : 0);
        return ResponseEntity.status(HttpStatus.CREATED).body(examRepository.save(e));
    }

    @PutMapping("/exams/{id}")
    public ResponseEntity<Exam> updateExam(@PathVariable Long id, @Valid @RequestBody ExamRequest req) {
        Exam e = examRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Exam not found"));
        e.setTitle(req.title().trim());
        e.setExamDate(req.examDate());
        e.setDescription(req.description());
        if (req.readinessPercent() != null) {
            e.setReadinessPercent(Math.max(0, Math.min(100, req.readinessPercent())));
        }
        return ResponseEntity.ok(examRepository.save(e));
    }

    @DeleteMapping("/exams/{id}")
    public ResponseEntity<Map<String, String>> deleteExam(@PathVariable Long id) {
        Exam e = examRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Exam not found"));
        examRepository.delete(e);
        return ResponseEntity.ok(Map.of("message", "Exam deleted"));
    }
}
