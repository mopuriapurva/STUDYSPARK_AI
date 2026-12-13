package com.studyspark.controller;

import com.studyspark.entity.Quiz;
import com.studyspark.entity.QuizAnswer;
import com.studyspark.entity.QuizAttempt;
import com.studyspark.entity.QuizQuestion;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.QuizAnswerRepository;
import com.studyspark.repository.QuizAttemptRepository;
import com.studyspark.repository.QuizQuestionRepository;
import com.studyspark.repository.QuizRepository;
import com.studyspark.security.SecurityUtils;
import com.studyspark.service.GamificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/quizzes")
public class QuizController {

    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final QuizAttemptRepository attemptRepository;
    private final QuizAnswerRepository answerRepository;
    private final GamificationService gamificationService;

    public QuizController(
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            QuizAttemptRepository attemptRepository,
            QuizAnswerRepository answerRepository,
            GamificationService gamificationService) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.gamificationService = gamificationService;
    }

    public record QuestionInput(
            @NotBlank String questionText,
            @NotBlank String optionA,
            @NotBlank String optionB,
            @NotBlank String optionC,
            @NotBlank String optionD,
            @NotBlank String correctOption,
            String explanation
    ) {}

    public record QuizRequest(
            @NotBlank(message = "Quiz title is required") String title,
            String description,
            Long subjectId,
            String difficulty,
            Integer timeLimitMinutes,
            Boolean isMockTest,
            List<QuestionInput> questions
    ) {}

    public record SubmitAttemptRequest(
            Integer timeTakenSeconds,
            Map<Long, String> answers
    ) {}

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> list() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Quiz> quizzes = quizRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Quiz q : quizzes) {
            List<QuizQuestion> qs = questionRepository.findByQuizIdOrderByOrderIndexAsc(q.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", q.getId());
            m.put("title", q.getTitle());
            m.put("description", q.getDescription());
            m.put("subjectId", q.getSubjectId());
            m.put("difficulty", q.getDifficulty());
            m.put("timeLimitMinutes", q.getTimeLimitMinutes());
            m.put("isMockTest", q.getIsMockTest() == 1);
            m.put("isAiGenerated", q.getIsAiGenerated() == 1);
            m.put("questionCount", qs.size());
            m.put("createdAt", q.getCreatedAt());
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody QuizRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Quiz q = new Quiz();
        q.setUserId(userId);
        q.setTitle(req.title().trim());
        q.setDescription(req.description());
        q.setSubjectId(req.subjectId());
        q.setDifficulty(req.difficulty() != null ? req.difficulty().toUpperCase() : "MEDIUM");
        q.setTimeLimitMinutes(req.timeLimitMinutes() != null ? req.timeLimitMinutes() : 15);
        q.setIsMockTest(Boolean.TRUE.equals(req.isMockTest()) ? 1 : 0);
        q = quizRepository.save(q);

        List<QuizQuestion> savedQuestions = new ArrayList<>();
        if (req.questions() != null) {
            int idx = 0;
            for (QuestionInput qi : req.questions()) {
                QuizQuestion qq = new QuizQuestion();
                qq.setQuizId(q.getId());
                qq.setQuestionText(qi.questionText());
                qq.setOptionA(qi.optionA());
                qq.setOptionB(qi.optionB());
                qq.setOptionC(qi.optionC());
                qq.setOptionD(qi.optionD());
                qq.setCorrectOption(qi.correctOption().toUpperCase());
                qq.setExplanation(qi.explanation());
                qq.setOrderIndex(idx++);
                savedQuestions.add(questionRepository.save(qq));
            }
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("quiz", q, "questions", savedQuestions));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Long id) {
        Quiz q = quizRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quiz not found"));
        List<QuizQuestion> questions = questionRepository.findByQuizIdOrderByOrderIndexAsc(id);
        return ResponseEntity.ok(Map.of("quiz", q, "questions", questions));
    }

    @PostMapping("/{id}/submit")
    @Transactional
    public ResponseEntity<Map<String, Object>> submit(@PathVariable Long id, @RequestBody SubmitAttemptRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Quiz q = quizRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quiz not found"));
        List<QuizQuestion> questions = questionRepository.findByQuizIdOrderByOrderIndexAsc(id);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setQuizId(id);
        attempt.setUserId(userId);
        attempt.setTotalQuestions(questions.size());
        attempt.setTimeTakenSeconds(req.timeTakenSeconds() != null ? req.timeTakenSeconds() : 0);
        attempt.setStartedAt(Instant.now().toString());
        attempt.setCompletedAt(Instant.now().toString());
        attempt = attemptRepository.save(attempt);

        int score = 0;
        List<Map<String, Object>> review = new ArrayList<>();
        Map<Long, String> submitted = req.answers() != null ? req.answers() : Map.of();

        for (QuizQuestion qq : questions) {
            String selected = submitted.get(qq.getId());
            boolean correct = selected != null && selected.equalsIgnoreCase(qq.getCorrectOption());
            if (correct) score++;

            QuizAnswer qa = new QuizAnswer();
            qa.setAttemptId(attempt.getId());
            qa.setQuestionId(qq.getId());
            qa.setSelectedOption(selected);
            qa.setIsCorrect(correct ? 1 : 0);
            answerRepository.save(qa);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("questionId", qq.getId());
            item.put("questionText", qq.getQuestionText());
            item.put("selectedOption", selected);
            item.put("correctOption", qq.getCorrectOption());
            item.put("isCorrect", correct);
            item.put("explanation", qq.getExplanation());
            review.add(item);
        }

        double pct = questions.isEmpty() ? 0.0 : (score * 100.0 / questions.size());
        attempt.setScore(score);
        attempt.setPercentage(Math.round(pct * 100.0) / 100.0);
        attempt = attemptRepository.save(attempt);

        gamificationService.recordActivity(userId, Math.max(1, attempt.getTimeTakenSeconds() / 60), 0, 20 + score * 5);

        return ResponseEntity.ok(Map.of(
                "attempt", attempt,
                "review", review
        ));
    }

    @GetMapping("/attempts")
    public ResponseEntity<List<QuizAttempt>> attempts() {
        return ResponseEntity.ok(attemptRepository.findByUserIdOrderByCreatedAtDesc(SecurityUtils.getCurrentUserId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        Quiz q = quizRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Quiz not found"));
        quizRepository.delete(q);
        return ResponseEntity.ok(Map.of("message", "Quiz deleted"));
    }
}
