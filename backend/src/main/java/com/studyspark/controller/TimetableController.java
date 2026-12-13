package com.studyspark.controller;

import com.studyspark.entity.TimetableClass;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.TimetableClassRepository;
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
@RequestMapping("/api/timetable")
public class TimetableController {

    private final TimetableClassRepository timetableRepository;

    public TimetableController(TimetableClassRepository timetableRepository) {
        this.timetableRepository = timetableRepository;
    }

    public record TimetableRequest(
            @NotBlank(message = "Class title is required") String title,
            Long subjectId,
            @NotNull(message = "Day of week is required (1=Mon..7=Sun)") Integer dayOfWeek,
            @NotBlank(message = "Start time is required") String startTime,
            @NotBlank(message = "End time is required") String endTime,
            String room,
            String instructor,
            String color
    ) {}

    @GetMapping
    public ResponseEntity<List<TimetableClass>> list(@RequestParam(required = false) Integer dayOfWeek) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (dayOfWeek != null) {
            return ResponseEntity.ok(timetableRepository.findByUserIdAndDayOfWeekOrderByStartTimeAsc(userId, dayOfWeek));
        }
        return ResponseEntity.ok(timetableRepository.findByUserIdOrderByDayOfWeekAscStartTimeAsc(userId));
    }

    @GetMapping("/today")
    public ResponseEntity<List<TimetableClass>> today() {
        Long userId = SecurityUtils.getCurrentUserId();
        int todayDow = LocalDate.now().getDayOfWeek().getValue();
        return ResponseEntity.ok(timetableRepository.findByUserIdAndDayOfWeekOrderByStartTimeAsc(userId, todayDow));
    }

    @PostMapping
    public ResponseEntity<TimetableClass> create(@Valid @RequestBody TimetableRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        TimetableClass tc = new TimetableClass();
        tc.setUserId(userId);
        apply(tc, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(timetableRepository.save(tc));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TimetableClass> update(@PathVariable Long id, @Valid @RequestBody TimetableRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        TimetableClass tc = timetableRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class not found"));
        apply(tc, req);
        return ResponseEntity.ok(timetableRepository.save(tc));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        TimetableClass tc = timetableRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Class not found"));
        timetableRepository.delete(tc);
        return ResponseEntity.ok(Map.of("message", "Class deleted"));
    }

    private void apply(TimetableClass tc, TimetableRequest req) {
        tc.setTitle(req.title().trim());
        tc.setSubjectId(req.subjectId());
        tc.setDayOfWeek(req.dayOfWeek());
        tc.setStartTime(req.startTime());
        tc.setEndTime(req.endTime());
        tc.setRoom(req.room());
        tc.setInstructor(req.instructor());
        tc.setColor(req.color() != null && !req.color().isBlank() ? req.color() : "#6C63FF");
    }
}
