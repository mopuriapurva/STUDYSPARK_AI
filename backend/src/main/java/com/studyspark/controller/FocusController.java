package com.studyspark.controller;

import com.studyspark.entity.FocusSession;
import com.studyspark.entity.Subject;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.FocusSessionRepository;
import com.studyspark.repository.SubjectRepository;
import com.studyspark.security.SecurityUtils;
import com.studyspark.service.GamificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/focus")
public class FocusController {

    private final FocusSessionRepository focusRepository;
    private final SubjectRepository subjectRepository;
    private final GamificationService gamificationService;

    public FocusController(
            FocusSessionRepository focusRepository,
            SubjectRepository subjectRepository,
            GamificationService gamificationService) {
        this.focusRepository = focusRepository;
        this.subjectRepository = subjectRepository;
        this.gamificationService = gamificationService;
    }

    public record StartFocusRequest(Long subjectId, String sessionType, Integer plannedMinutes, String treeType) {}
    public record CompleteFocusRequest(Integer actualMinutes, Integer distractionsCount, Boolean completed) {}

    @GetMapping
    public ResponseEntity<List<FocusSession>> history() {
        return ResponseEntity.ok(focusRepository.findByUserIdOrderByStartedAtDesc(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/garden")
    public ResponseEntity<Map<String, Object>> garden() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<FocusSession> sessions = focusRepository.findByUserIdOrderByStartedAtDesc(userId);
        int totalMinutes = sessions.stream().mapToInt(FocusSession::getActualMinutes).sum();
        long completedTrees = sessions.stream().filter(s -> s.getCompleted() == 1).count();
        List<String> unlockedTrees = new ArrayList<>(List.of("OAK", "PINE"));
        if (completedTrees >= 3) unlockedTrees.add("CHERRY");
        if (completedTrees >= 6) unlockedTrees.add("MAPLE");
        if (completedTrees >= 10) unlockedTrees.add("BAMBOO");

        return ResponseEntity.ok(Map.of(
                "totalMinutes", totalMinutes,
                "completedTrees", completedTrees,
                "unlockedTreeTypes", unlockedTrees,
                "sessions", sessions
        ));
    }

    @PostMapping("/start")
    public ResponseEntity<FocusSession> start(@RequestBody StartFocusRequest req) {
        FocusSession fs = new FocusSession();
        fs.setUserId(SecurityUtils.getCurrentUserId());
        fs.setSubjectId(req.subjectId());
        fs.setSessionType(req.sessionType() != null ? req.sessionType().toUpperCase() : "POMODORO");
        fs.setPlannedMinutes(req.plannedMinutes() != null && req.plannedMinutes() > 0 ? req.plannedMinutes() : 25);
        fs.setTreeType(req.treeType() != null ? req.treeType().toUpperCase() : "OAK");
        fs.setTreeStage("SEED");
        fs.setStartedAt(Instant.now().toString());
        return ResponseEntity.status(HttpStatus.CREATED).body(focusRepository.save(fs));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<FocusSession> complete(@PathVariable Long id, @RequestBody CompleteFocusRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        FocusSession fs = focusRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Focus session not found"));

        int actual = req.actualMinutes() != null ? req.actualMinutes() : fs.getPlannedMinutes();
        boolean done = req.completed() == null || req.completed();
        fs.setActualMinutes(actual);
        fs.setDistractionsCount(req.distractionsCount() != null ? req.distractionsCount() : 0);
        fs.setCompleted(done ? 1 : 0);
        fs.setTreeStage(done ? "MATURE" : (actual >= fs.getPlannedMinutes() / 2 ? "SAPLING" : "SPROUT"));
        fs.setEndedAt(Instant.now().toString());
        fs = focusRepository.save(fs);

        if (fs.getSubjectId() != null && actual > 0) {
            subjectRepository.findByIdAndUserId(fs.getSubjectId(), userId).ifPresent(subj -> {
                subj.setStudiedMinutes(subj.getStudiedMinutes() + actual);
                subjectRepository.save(subj);
            });
        }

        if (actual > 0) {
            gamificationService.recordActivity(userId, actual, 0, done ? 30 + actual : actual);
        }
        return ResponseEntity.ok(fs);
    }
}
