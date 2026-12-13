package com.studyspark.ai;

import com.studyspark.entity.PdfConversation;
import com.studyspark.entity.PdfMessage;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.PdfConversationRepository;
import com.studyspark.repository.PdfMessageRepository;
import com.studyspark.security.SecurityUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiService aiService;
    private final PdfConversationRepository conversationRepository;
    private final PdfMessageRepository messageRepository;

    public AiController(
            AiService aiService,
            PdfConversationRepository conversationRepository,
            PdfMessageRepository messageRepository) {
        this.aiService = aiService;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    public record DoubtRequest(String question, String subject, String imageBase64) {}
    public record GenerateQuizRequest(String title, String topic, Long documentId, Long noteId, Long subjectId, String difficulty, Integer questionCount) {}
    public record ChatPdfRequest(@NotNull Long documentId, Long conversationId, @NotBlank String question) {}
    public record AssistantRequest(@NotBlank String message, String subject) {}

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "configured", aiService.isConfigured(),
                "message", aiService.isConfigured()
                        ? "AI service is configured and ready"
                        : "AI_API_KEY is not configured on the backend"
        ));
    }

    @PostMapping("/doubt-solver")
    public ResponseEntity<Map<String, Object>> doubtSolver(@RequestBody DoubtRequest req) {
        if ((req.question() == null || req.question().isBlank()) && (req.imageBase64() == null || req.imageBase64().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please provide a question or upload an image");
        }
        return ResponseEntity.ok(aiService.solveDoubt(req.question(), req.subject(), req.imageBase64()));
    }

    @PostMapping("/quiz-generator")
    public ResponseEntity<Map<String, Object>> quizGenerator(@RequestBody GenerateQuizRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        int count = req.questionCount() != null ? req.questionCount() : 5;
        return ResponseEntity.status(HttpStatus.CREATED).body(
                aiService.generateQuiz(userId, req.title(), req.topic(), req.documentId(), req.noteId(), req.subjectId(), req.difficulty(), count, false)
        );
    }

    @PostMapping("/mock-test")
    public ResponseEntity<Map<String, Object>> mockTest(@RequestBody GenerateQuizRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        int count = req.questionCount() != null ? req.questionCount() : 10;
        return ResponseEntity.status(HttpStatus.CREATED).body(
                aiService.generateQuiz(userId, req.title(), req.topic(), req.documentId(), req.noteId(), req.subjectId(), req.difficulty(), count, true)
        );
    }

    @PostMapping("/chat-pdf")
    public ResponseEntity<Map<String, Object>> chatPdf(@Valid @RequestBody ChatPdfRequest req) {
        return ResponseEntity.ok(aiService.chatWithPdf(SecurityUtils.getCurrentUserId(), req.documentId(), req.conversationId(), req.question()));
    }

    @GetMapping("/chat-pdf/conversations")
    public ResponseEntity<List<PdfConversation>> listConversations() {
        return ResponseEntity.ok(conversationRepository.findByUserIdOrderByUpdatedAtDesc(SecurityUtils.getCurrentUserId()));
    }

    @GetMapping("/chat-pdf/conversations/{id}/messages")
    public ResponseEntity<List<PdfMessage>> getMessages(@PathVariable Long id) {
        conversationRepository.findByIdAndUserId(id, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        return ResponseEntity.ok(messageRepository.findByConversationIdOrderByIdAsc(id));
    }

    @PostMapping("/assistant")
    public ResponseEntity<Map<String, Object>> assistant(@Valid @RequestBody AssistantRequest req) {
        return ResponseEntity.ok(aiService.assistantChat(req.message(), req.subject()));
    }
}
