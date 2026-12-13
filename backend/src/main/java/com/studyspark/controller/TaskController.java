package com.studyspark.controller;

import com.studyspark.entity.Task;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.TaskRepository;
import com.studyspark.security.SecurityUtils;
import com.studyspark.service.GamificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskRepository taskRepository;
    private final GamificationService gamificationService;

    public TaskController(TaskRepository taskRepository, GamificationService gamificationService) {
        this.taskRepository = taskRepository;
        this.gamificationService = gamificationService;
    }

    public record TaskRequest(
            @NotBlank(message = "Task title is required") String title,
            String description,
            Long subjectId,
            String priority,
            String category,
            String status,
            String dueDate,
            String reminderAt,
            Boolean isRecurring,
            String recurrencePattern,
            Integer progressPercent
    ) {}

    @GetMapping
    public ResponseEntity<List<Task>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean overdue) {
        Long userId = SecurityUtils.getCurrentUserId();
        String today = LocalDate.now().toString();
        List<Task> tasks = taskRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(t -> status == null || status.isBlank() || status.equalsIgnoreCase(t.getStatus()))
                .filter(t -> category == null || category.isBlank() || category.equalsIgnoreCase(t.getCategory()))
                .filter(t -> priority == null || priority.isBlank() || priority.equalsIgnoreCase(t.getPriority()))
                .filter(t -> search == null || search.isBlank()
                        || t.getTitle().toLowerCase().contains(search.toLowerCase())
                        || (t.getDescription() != null && t.getDescription().toLowerCase().contains(search.toLowerCase())))
                .filter(t -> overdue == null || !overdue || (!"COMPLETED".equals(t.getStatus()) && t.getDueDate() != null && t.getDueDate().compareTo(today) < 0))
                .toList();
        return ResponseEntity.ok(tasks);
    }

    @PostMapping
    public ResponseEntity<Task> create(@Valid @RequestBody TaskRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Task t = new Task();
        t.setUserId(userId);
        applyRequest(t, req);
        t = taskRepository.save(t);
        return ResponseEntity.status(HttpStatus.CREATED).body(t);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Task> get(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Task t = taskRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Task not found"));
        return ResponseEntity.ok(t);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Task> update(@PathVariable Long id, @Valid @RequestBody TaskRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Task t = taskRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Task not found"));
        boolean wasCompleted = "COMPLETED".equals(t.getStatus());
        applyRequest(t, req);
        boolean isNowCompleted = "COMPLETED".equals(t.getStatus());
        if (!wasCompleted && isNowCompleted) {
            t.setCompletedAt(Instant.now().toString());
            t.setProgressPercent(100);
        } else if (!isNowCompleted) {
            t.setCompletedAt(null);
        }
        t = taskRepository.save(t);
        if (!wasCompleted && isNowCompleted) {
            gamificationService.recordActivity(userId, 0, 1, 25);
        }
        return ResponseEntity.ok(t);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Task t = taskRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Task not found"));
        taskRepository.delete(t);
        return ResponseEntity.ok(Map.of("message", "Task deleted"));
    }

    private void applyRequest(Task t, TaskRequest req) {
        t.setTitle(req.title().trim());
        t.setDescription(req.description());
        t.setSubjectId(req.subjectId());
        t.setPriority(req.priority() != null ? req.priority().toUpperCase() : "MEDIUM");
        t.setCategory(req.category() != null ? req.category().toUpperCase() : "TASK");
        t.setStatus(req.status() != null ? req.status().toUpperCase() : "TODO");
        t.setDueDate(req.dueDate());
        t.setReminderAt(req.reminderAt());
        t.setIsRecurring(Boolean.TRUE.equals(req.isRecurring()) ? 1 : 0);
        t.setRecurrencePattern(req.recurrencePattern());
        if (req.progressPercent() != null) {
            t.setProgressPercent(Math.max(0, Math.min(100, req.progressPercent())));
        }
    }
}
