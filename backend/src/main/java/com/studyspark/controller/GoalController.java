package com.studyspark.controller;

import com.studyspark.entity.Goal;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.GoalRepository;
import com.studyspark.security.SecurityUtils;
import com.studyspark.service.GamificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/goals")
public class GoalController {

    private final GoalRepository goalRepository;
    private final GamificationService gamificationService;

    public GoalController(GoalRepository goalRepository, GamificationService gamificationService) {
        this.goalRepository = goalRepository;
        this.gamificationService = gamificationService;
    }

    public record GoalRequest(
            @NotBlank(message = "Goal title is required") String title,
            String description,
            String goalType,
            Integer targetValue,
            Integer currentValue,
            String unit,
            String startDate,
            String endDate,
            Integer xpReward
    ) {}

    @GetMapping
    public ResponseEntity<List<Goal>> list() {
        return ResponseEntity.ok(goalRepository.findByUserIdOrderByCreatedAtDesc(SecurityUtils.getCurrentUserId()));
    }

    @PostMapping
    public ResponseEntity<Goal> create(@Valid @RequestBody GoalRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Goal g = new Goal();
        g.setUserId(userId);
        apply(g, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(goalRepository.save(g));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Goal> get(@PathVariable Long id) {
        Goal g = goalRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));
        return ResponseEntity.ok(g);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Goal> update(@PathVariable Long id, @Valid @RequestBody GoalRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Goal g = goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));
        boolean wasCompleted = g.getIsCompleted() == 1;
        apply(g, req);
        if (!wasCompleted && g.getCurrentValue() >= g.getTargetValue()) {
            g.setIsCompleted(1);
            gamificationService.recordActivity(userId, 0, 0, g.getXpReward());
        }
        return ResponseEntity.ok(goalRepository.save(g));
    }

    @PatchMapping("/{id}/progress")
    public ResponseEntity<Goal> incrementProgress(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Long userId = SecurityUtils.getCurrentUserId();
        Goal g = goalRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));
        int delta = body.getOrDefault("delta", 1);
        boolean wasCompleted = g.getIsCompleted() == 1;
        g.setCurrentValue(Math.max(0, g.getCurrentValue() + delta));
        if (!wasCompleted && g.getCurrentValue() >= g.getTargetValue()) {
            g.setIsCompleted(1);
            gamificationService.recordActivity(userId, 0, 0, g.getXpReward());
        }
        return ResponseEntity.ok(goalRepository.save(g));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Goal g = goalRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));
        goalRepository.delete(g);
        return ResponseEntity.ok(Map.of("message", "Goal deleted"));
    }

    private void apply(Goal g, GoalRequest req) {
        g.setTitle(req.title().trim());
        g.setDescription(req.description());
        g.setGoalType(req.goalType() != null ? req.goalType().toUpperCase() : "DAILY");
        g.setTargetValue(req.targetValue() != null && req.targetValue() > 0 ? req.targetValue() : 1);
        g.setCurrentValue(req.currentValue() != null ? Math.max(0, req.currentValue()) : 0);
        g.setUnit(req.unit() != null ? req.unit().toUpperCase() : "TASKS");
        String today = LocalDate.now().toString();
        g.setStartDate(req.startDate() != null ? req.startDate() : today);
        g.setEndDate(req.endDate() != null ? req.endDate() : today);
        g.setXpReward(req.xpReward() != null ? req.xpReward() : 50);
        g.setIsCompleted(g.getCurrentValue() >= g.getTargetValue() ? 1 : 0);
    }
}
