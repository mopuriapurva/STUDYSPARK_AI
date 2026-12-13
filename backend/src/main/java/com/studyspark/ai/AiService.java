package com.studyspark.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studyspark.entity.*;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class AiService {

    private final String provider;
    private final String apiKey;
    private final String apiUrl;
    private final String model;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final UploadedDocumentRepository documentRepository;
    private final NoteRepository noteRepository;
    private final QuizRepository quizRepository;
    private final QuizQuestionRepository questionRepository;
    private final PdfConversationRepository conversationRepository;
    private final PdfMessageRepository messageRepository;

    public AiService(
            @Value("${studyspark.ai.provider:openai}") String provider,
            @Value("${studyspark.ai.api-key:}") String apiKey,
            @Value("${studyspark.ai.api-url}") String apiUrl,
            @Value("${studyspark.ai.model}") String model,
            ObjectMapper objectMapper,
            UploadedDocumentRepository documentRepository,
            NoteRepository noteRepository,
            QuizRepository quizRepository,
            QuizQuestionRepository questionRepository,
            PdfConversationRepository conversationRepository,
            PdfMessageRepository messageRepository) {
        this.provider = provider;
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.model = model;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.create();
        this.documentRepository = documentRepository;
        this.noteRepository = noteRepository;
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }

    private void ensureConfigured() {
        if (!isConfigured()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service is not configured. Please set the AI_API_KEY environment variable on the StudySpark backend."
            );
        }
    }

    public Map<String, Object> solveDoubt(String question, String subject, String imageBase64) {
        ensureConfigured();
        String systemPrompt = "You are StudySpark AI Doubt Solver, an expert academic tutor. "
                + "Always structure your response cleanly using these exact Markdown sections:\n"
                + "### Answer\n(concise final answer)\n\n"
                + "### Step-by-Step Explanation\n1. Step 1\n2. Step 2\n\n"
                + "### Key Takeaway\n(one-sentence summary)";
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));

        String userText = (subject != null && !subject.isBlank() ? "Subject: " + subject + "\n" : "")
                + "Question: " + (question != null ? question : "Please solve the problem in the attached image.");

        if (imageBase64 != null && !imageBase64.isBlank()) {
            List<Map<String, Object>> contentParts = new ArrayList<>();
            contentParts.add(Map.of("type", "text", "text", userText));
            String dataUrl = imageBase64.startsWith("data:") ? imageBase64 : "data:image/jpeg;base64," + imageBase64;
            contentParts.add(Map.of("type", "image_url", "image_url", Map.of("url", dataUrl)));
            messages.add(Map.of("role", "user", "content", contentParts));
        } else {
            messages.add(Map.of("role", "user", "content", userText));
        }

        String answer = callChatCompletion(messages);
        return Map.of("solution", answer, "subject", subject != null ? subject : "General");
    }

    @Transactional
    public Map<String, Object> generateQuiz(
            Long userId,
            String title,
            String topic,
            Long documentId,
            Long noteId,
            Long subjectId,
            String difficulty,
            int count,
            boolean isMockTest) {
        ensureConfigured();
        StringBuilder sourceText = new StringBuilder();
        if (topic != null && !topic.isBlank()) {
            sourceText.append("Topic: ").append(topic).append("\n");
        }
        if (documentId != null) {
            UploadedDocument doc = documentRepository.findByIdAndUserId(documentId, userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));
            if (doc.getExtractedText() != null) {
                String text = doc.getExtractedText();
                sourceText.append("Document Content:\n")
                        .append(text.substring(0, Math.min(text.length(), 8000)))
                        .append("\n");
            }
        }
        if (noteId != null) {
            Note note = noteRepository.findByIdAndUserId(noteId, userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Note not found"));
            sourceText.append("Note Content (").append(note.getTitle()).append("):\n")
                    .append(note.getContent()).append("\n");
        }

        if (sourceText.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Provide a topic, noteId, or documentId to generate questions");
        }

        int qCount = Math.max(1, Math.min(30, count));
        String diff = difficulty != null ? difficulty.toUpperCase() : "MEDIUM";
        String prompt = "Generate exactly " + qCount + " multiple-choice questions at " + diff + " difficulty based on:\n"
                + sourceText + "\n"
                + "Respond ONLY with a valid JSON array of objects, each having keys: "
                + "\"questionText\", \"optionA\", \"optionB\", \"optionC\", \"optionD\", \"correctOption\" (one of A, B, C, D), \"explanation\".";

        String raw = callChatCompletion(List.of(
                Map.of("role", "system", "content", "You are a strict JSON quiz generator. Output only valid JSON array."),
                Map.of("role", "user", "content", prompt)
        ));

        List<Map<String, String>> parsed = parseJsonArray(raw);

        Quiz quiz = new Quiz();
        quiz.setUserId(userId);
        quiz.setSubjectId(subjectId);
        quiz.setTitle(title != null && !title.isBlank() ? title : (isMockTest ? "AI Mock Test: " : "AI Quiz: ") + (topic != null ? topic : "Study Material"));
        quiz.setDescription("Generated by StudySpark AI");
        quiz.setDifficulty(diff);
        quiz.setTimeLimitMinutes(isMockTest ? Math.max(15, qCount * 2) : Math.max(5, qCount));
        quiz.setIsMockTest(isMockTest ? 1 : 0);
        quiz.setIsAiGenerated(1);
        quiz = quizRepository.save(quiz);

        List<QuizQuestion> savedQuestions = new ArrayList<>();
        int idx = 0;
        for (Map<String, String> item : parsed) {
            QuizQuestion qq = new QuizQuestion();
            qq.setQuizId(quiz.getId());
            qq.setQuestionText(item.getOrDefault("questionText", "Question " + (idx + 1)));
            qq.setOptionA(item.getOrDefault("optionA", "Option A"));
            qq.setOptionB(item.getOrDefault("optionB", "Option B"));
            qq.setOptionC(item.getOrDefault("optionC", "Option C"));
            qq.setOptionD(item.getOrDefault("optionD", "Option D"));
            qq.setCorrectOption(item.getOrDefault("correctOption", "A").toUpperCase().substring(0, 1));
            qq.setExplanation(item.getOrDefault("explanation", ""));
            qq.setOrderIndex(idx++);
            savedQuestions.add(questionRepository.save(qq));
        }

        return Map.of("quiz", quiz, "questions", savedQuestions);
    }

    @Transactional
    public Map<String, Object> chatWithPdf(Long userId, Long documentId, Long conversationId, String question) {
        ensureConfigured();
        UploadedDocument doc = documentRepository.findByIdAndUserId(documentId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document not found"));

        PdfConversation conv;
        if (conversationId != null) {
            conv = conversationRepository.findByIdAndUserId(conversationId, userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Conversation not found"));
        } else {
            conv = new PdfConversation();
            conv.setUserId(userId);
            conv.setDocumentId(documentId);
            conv.setTitle("Chat: " + doc.getOriginalName());
            conv = conversationRepository.save(conv);
        }

        PdfMessage userMsg = new PdfMessage();
        userMsg.setConversationId(conv.getId());
        userMsg.setRole("USER");
        userMsg.setContent(question);
        messageRepository.save(userMsg);

        String pdfText = doc.getExtractedText() != null ? doc.getExtractedText() : "";
        String snippet = pdfText.substring(0, Math.min(pdfText.length(), 12000));

        String systemPrompt = "You are StudySpark Chat with PDF assistant. Answer the user's question strictly using the provided PDF text. "
                + "Cite page numbers like [Page X] whenever possible.";
        String userPrompt = "PDF Document (" + doc.getOriginalName() + "):\n" + snippet + "\n\nQuestion: " + question;

        String answer = callChatCompletion(List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
        ));

        PdfMessage aiMsg = new PdfMessage();
        aiMsg.setConversationId(conv.getId());
        aiMsg.setRole("ASSISTANT");
        aiMsg.setContent(answer);
        aiMsg = messageRepository.save(aiMsg);

        return Map.of("conversation", conv, "userMessage", userMsg, "assistantMessage", aiMsg);
    }

    public Map<String, Object> assistantChat(String message, String subject) {
        ensureConfigured();
        String systemPrompt = "You are StudySpark AI Study Assistant. Help students understand concepts, plan their study, "
                + "prepare for exams, and connect them with StudySpark features (Tasks, Pomodoro Focus Tree, Flashcards, Quizzes, Notes). "
                + "Always format your answers cleanly with Markdown headings (###), bullet points, or numbered steps.";
        String userPrompt = (subject != null && !subject.isBlank() ? "[Subject: " + subject + "] " : "") + message;
        String reply = callChatCompletion(List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
        ));
        return Map.of("reply", reply);
    }

    private String callChatCompletion(List<Map<String, Object>> messages) {
        if ("gemini".equalsIgnoreCase(provider) || apiKey.startsWith("AIza") || apiKey.startsWith("AQ.")) {
            return callGemini(messages);
        }
        try {
            Map<String, Object> payload = Map.of(
                    "model", model,
                    "messages", messages,
                    "temperature", 0.4
            );
            String responseBody = restClient.post()
                    .uri(apiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(payload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            return root.path("choices").get(0).path("message").path("content").asText();
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "External AI API call failed: " + ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private String callGemini(List<Map<String, Object>> messages) {
        try {
            String geminiModel = (model == null || model.isBlank() || model.startsWith("gpt-"))
                    ? "gemini-2.5-flash"
                    : model;
            String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + apiKey;

            String systemInstruction = null;
            List<Map<String, Object>> contents = new ArrayList<>();

            for (Map<String, Object> msg : messages) {
                String role = String.valueOf(msg.get("role"));
                Object contentObj = msg.get("content");

                if ("system".equals(role)) {
                    systemInstruction = String.valueOf(contentObj);
                    continue;
                }

                List<Map<String, Object>> parts = new ArrayList<>();
                if (contentObj instanceof String text) {
                    parts.add(Map.of("text", text));
                } else if (contentObj instanceof List<?> list) {
                    for (Object item : list) {
                        if (item instanceof Map<?, ?> partMap) {
                            String type = String.valueOf(partMap.get("type"));
                            if ("text".equals(type)) {
                                parts.add(Map.of("text", String.valueOf(partMap.get("text"))));
                            } else if ("image_url".equals(type) && partMap.get("image_url") instanceof Map<?, ?> imgMap) {
                                String dataUrl = String.valueOf(imgMap.get("url"));
                                String mime = "image/jpeg";
                                String base64 = dataUrl;
                                if (dataUrl.startsWith("data:") && dataUrl.contains(",")) {
                                    int semi = dataUrl.indexOf(';');
                                    int comma = dataUrl.indexOf(',');
                                    if (semi > 5) mime = dataUrl.substring(5, semi);
                                    base64 = dataUrl.substring(comma + 1);
                                }
                                parts.add(Map.of("inline_data", Map.of("mime_type", mime, "data", base64)));
                            }
                        }
                    }
                }
                contents.add(Map.of("role", "assistant".equals(role) ? "model" : "user", "parts", parts));
            }

            Map<String, Object> payload = new LinkedHashMap<>();
            if (systemInstruction != null) {
                payload.put("system_instruction", Map.of("parts", List.of(Map.of("text", systemInstruction))));
            }
            payload.put("contents", contents);
            payload.put("generationConfig", Map.of("temperature", 0.4));

            String responseBody = restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            return root.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Google Gemini API call failed: " + ex.getMessage());
        }
    }

    private List<Map<String, String>> parseJsonArray(String raw) {
        try {
            String cleaned = raw.trim();
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```[a-zA-Z]*\\n?", "").replaceAll("```$", "").trim();
            }
            return objectMapper.readValue(cleaned, new TypeReference<>() {});
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Failed to parse AI quiz response as JSON");
        }
    }
}
