package com.studyspark.controller;

import com.studyspark.entity.Chapter;
import com.studyspark.entity.Subject;
import com.studyspark.entity.SyllabusTopic;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.ChapterRepository;
import com.studyspark.repository.SubjectRepository;
import com.studyspark.repository.SyllabusTopicRepository;
import com.studyspark.security.SecurityUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final SyllabusTopicRepository topicRepository;

    public SubjectController(
            SubjectRepository subjectRepository,
            ChapterRepository chapterRepository,
            SyllabusTopicRepository topicRepository) {
        this.subjectRepository = subjectRepository;
        this.chapterRepository = chapterRepository;
        this.topicRepository = topicRepository;
    }

    public record SubjectRequest(
            @NotBlank(message = "Subject name is required") String name,
            String code,
            String color,
            String instructor,
            Integer targetHours,
            Double strengthScore
    ) {}

    public record ChapterRequest(@NotBlank(message = "Chapter title is required") String title, String description, Integer orderIndex, Boolean isCompleted) {}
    public record TopicRequest(@NotBlank(message = "Topic title is required") String title, Boolean isCompleted, String difficulty, String notes) {}

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Subject> subjects = subjectRepository.findByUserIdOrderByNameAsc(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Subject s : subjects) {
            result.add(buildSubjectWithProgress(s, false));
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping
    public ResponseEntity<Subject> create(@Valid @RequestBody SubjectRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Subject s = new Subject();
        s.setUserId(userId);
        applySubject(s, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(subjectRepository.save(s));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Subject s = subjectRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found"));
        return ResponseEntity.ok(buildSubjectWithProgress(s, true));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Subject> update(@PathVariable Long id, @Valid @RequestBody SubjectRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Subject s = subjectRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found"));
        applySubject(s, req);
        return ResponseEntity.ok(subjectRepository.save(s));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        Subject s = subjectRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found"));
        subjectRepository.delete(s);
        return ResponseEntity.ok(Map.of("message", "Subject deleted"));
    }

    @PostMapping("/{subjectId}/chapters")
    public ResponseEntity<Chapter> addChapter(@PathVariable Long subjectId, @Valid @RequestBody ChapterRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        subjectRepository.findByIdAndUserId(subjectId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Subject not found"));
        Chapter c = new Chapter();
        c.setSubjectId(subjectId);
        c.setTitle(req.title().trim());
        c.setDescription(req.description());
        c.setOrderIndex(req.orderIndex() != null ? req.orderIndex() : 0);
        c.setIsCompleted(Boolean.TRUE.equals(req.isCompleted()) ? 1 : 0);
        return ResponseEntity.status(HttpStatus.CREATED).body(chapterRepository.save(c));
    }

    @PatchMapping("/chapters/{chapterId}/toggle")
    public ResponseEntity<Chapter> toggleChapter(@PathVariable Long chapterId) {
        Chapter c = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chapter not found"));
        verifySubjectOwnership(c.getSubjectId());
        c.setIsCompleted(c.getIsCompleted() == 1 ? 0 : 1);
        return ResponseEntity.ok(chapterRepository.save(c));
    }

    @DeleteMapping("/chapters/{chapterId}")
    public ResponseEntity<Map<String, String>> deleteChapter(@PathVariable Long chapterId) {
        Chapter c = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chapter not found"));
        verifySubjectOwnership(c.getSubjectId());
        chapterRepository.delete(c);
        return ResponseEntity.ok(Map.of("message", "Chapter deleted"));
    }

    @PostMapping("/chapters/{chapterId}/topics")
    public ResponseEntity<SyllabusTopic> addTopic(@PathVariable Long chapterId, @Valid @RequestBody TopicRequest req) {
        Chapter c = chapterRepository.findById(chapterId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chapter not found"));
        verifySubjectOwnership(c.getSubjectId());
        SyllabusTopic t = new SyllabusTopic();
        t.setChapterId(chapterId);
        t.setTitle(req.title().trim());
        t.setIsCompleted(Boolean.TRUE.equals(req.isCompleted()) ? 1 : 0);
        t.setDifficulty(req.difficulty() != null ? req.difficulty().toUpperCase() : "MEDIUM");
        t.setNotes(req.notes());
        return ResponseEntity.status(HttpStatus.CREATED).body(topicRepository.save(t));
    }

    @PatchMapping("/topics/{topicId}/toggle")
    public ResponseEntity<SyllabusTopic> toggleTopic(@PathVariable Long topicId) {
        SyllabusTopic t = topicRepository.findById(topicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Topic not found"));
        Chapter c = chapterRepository.findById(t.getChapterId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chapter not found"));
        verifySubjectOwnership(c.getSubjectId());
        t.setIsCompleted(t.getIsCompleted() == 1 ? 0 : 1);
        return ResponseEntity.ok(topicRepository.save(t));
    }

    @DeleteMapping("/topics/{topicId}")
    public ResponseEntity<Map<String, String>> deleteTopic(@PathVariable Long topicId) {
        SyllabusTopic t = topicRepository.findById(topicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Topic not found"));
        Chapter c = chapterRepository.findById(t.getChapterId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Chapter not found"));
        verifySubjectOwnership(c.getSubjectId());
        topicRepository.delete(t);
        return ResponseEntity.ok(Map.of("message", "Topic deleted"));
    }

    private void verifySubjectOwnership(Long subjectId) {
        Long userId = SecurityUtils.getCurrentUserId();
        subjectRepository.findByIdAndUserId(subjectId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Access denied"));
    }

    private void applySubject(Subject s, SubjectRequest req) {
        s.setName(req.name().trim());
        s.setCode(req.code());
        s.setColor(req.color() != null && !req.color().isBlank() ? req.color() : "#6C63FF");
        s.setInstructor(req.instructor());
        if (req.targetHours() != null) s.setTargetHours(req.targetHours());
        if (req.strengthScore() != null) s.setStrengthScore(req.strengthScore());
    }

    private Map<String, Object> buildSubjectWithProgress(Subject s, boolean includeDetails) {
        List<Chapter> chapters = chapterRepository.findBySubjectIdOrderByOrderIndexAsc(s.getId());
        int totalTopics = 0;
        int completedTopics = 0;
        List<Map<String, Object>> chapterList = new ArrayList<>();
        for (Chapter c : chapters) {
            List<SyllabusTopic> topics = topicRepository.findByChapterIdOrderByIdAsc(c.getId());
            totalTopics += topics.size();
            completedTopics += (int) topics.stream().filter(t -> t.getIsCompleted() == 1).count();
            if (includeDetails) {
                Map<String, Object> cm = new LinkedHashMap<>();
                cm.put("id", c.getId());
                cm.put("title", c.getTitle());
                cm.put("description", c.getDescription());
                cm.put("isCompleted", c.getIsCompleted() == 1);
                cm.put("topics", topics);
                chapterList.add(cm);
            }
        }
        int progress = totalTopics > 0 ? (completedTopics * 100 / totalTopics) : 0;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("name", s.getName());
        m.put("code", s.getCode());
        m.put("color", s.getColor());
        m.put("instructor", s.getInstructor());
        m.put("targetHours", s.getTargetHours());
        m.put("studiedMinutes", s.getStudiedMinutes());
        m.put("strengthScore", s.getStrengthScore());
        m.put("totalChapters", chapters.size());
        m.put("totalTopics", totalTopics);
        m.put("completedTopics", completedTopics);
        m.put("syllabusProgress", progress);
        if (includeDetails) m.put("chapters", chapterList);
        return m;
    }
}
