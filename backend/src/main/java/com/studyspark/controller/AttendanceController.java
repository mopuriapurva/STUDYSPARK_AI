package com.studyspark.controller;

import com.studyspark.entity.AttendanceRecord;
import com.studyspark.entity.Subject;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.AttendanceRecordRepository;
import com.studyspark.repository.SubjectRepository;
import com.studyspark.security.SecurityUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceRecordRepository attendanceRepository;
    private final SubjectRepository subjectRepository;

    public AttendanceController(AttendanceRecordRepository attendanceRepository, SubjectRepository subjectRepository) {
        this.attendanceRepository = attendanceRepository;
        this.subjectRepository = subjectRepository;
    }

    public record AttendanceRequest(
            @NotNull(message = "Subject ID is required") Long subjectId,
            @NotBlank(message = "Date is required") String recordDate,
            @NotBlank(message = "Status is required") String status,
            String notes
    ) {}

    @GetMapping
    public ResponseEntity<List<AttendanceRecord>> list(@RequestParam(required = false) Long subjectId) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (subjectId != null) {
            return ResponseEntity.ok(attendanceRepository.findByUserIdAndSubjectIdOrderByRecordDateDesc(userId, subjectId));
        }
        return ResponseEntity.ok(attendanceRepository.findByUserIdOrderByRecordDateDesc(userId));
    }

    @GetMapping("/summary")
    public ResponseEntity<List<Map<String, Object>>> summary() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Subject> subjects = subjectRepository.findByUserIdOrderByNameAsc(userId);
        List<AttendanceRecord> all = attendanceRepository.findByUserIdOrderByRecordDateDesc(userId);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Subject s : subjects) {
            List<AttendanceRecord> recs = all.stream().filter(r -> r.getSubjectId().equals(s.getId())).toList();
            long present = recs.stream().filter(r -> "PRESENT".equalsIgnoreCase(r.getStatus()) || "LATE".equalsIgnoreCase(r.getStatus())).count();
            long total = recs.size();
            double pct = total == 0 ? 100.0 : Math.round((present * 10000.0 / total)) / 100.0;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("subjectId", s.getId());
            m.put("subjectName", s.getName());
            m.put("color", s.getColor());
            m.put("present", present);
            m.put("total", total);
            m.put("percentage", pct);
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping
    public ResponseEntity<AttendanceRecord> create(@Valid @RequestBody AttendanceRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        subjectRepository.findByIdAndUserId(req.subjectId(), userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found"));
        AttendanceRecord ar = new AttendanceRecord();
        ar.setUserId(userId);
        ar.setSubjectId(req.subjectId());
        ar.setRecordDate(req.recordDate());
        ar.setStatus(req.status().toUpperCase());
        ar.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(attendanceRepository.save(ar));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        AttendanceRecord ar = attendanceRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attendance record not found"));
        attendanceRepository.delete(ar);
        return ResponseEntity.ok(Map.of("message", "Attendance record deleted"));
    }
}
