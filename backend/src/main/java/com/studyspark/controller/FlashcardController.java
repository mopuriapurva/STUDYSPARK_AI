package com.studyspark.controller;

import com.studyspark.entity.Flashcard;
import com.studyspark.entity.FlashcardDeck;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.FlashcardDeckRepository;
import com.studyspark.repository.FlashcardRepository;
import com.studyspark.security.SecurityUtils;
import com.studyspark.service.GamificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@RequestMapping("/api/flashcards")
public class FlashcardController {

    private final FlashcardDeckRepository deckRepository;
    private final FlashcardRepository cardRepository;
    private final GamificationService gamificationService;

    public FlashcardController(
            FlashcardDeckRepository deckRepository,
            FlashcardRepository cardRepository,
            GamificationService gamificationService) {
        this.deckRepository = deckRepository;
        this.cardRepository = cardRepository;
        this.gamificationService = gamificationService;
    }

    public record DeckRequest(@NotBlank(message = "Deck title is required") String title, String description, String category, Long subjectId) {}
    public record CardRequest(@NotBlank(message = "Front text is required") String frontText, @NotBlank(message = "Back text is required") String backText) {}
    public record ReviewRequest(int quality) {} // 0..5 SM-2 quality

    @GetMapping("/decks")
    public ResponseEntity<List<Map<String, Object>>> listDecks() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<FlashcardDeck> decks = deckRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (FlashcardDeck d : decks) {
            List<Flashcard> cards = cardRepository.findByDeckIdOrderByIdAsc(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("title", d.getTitle());
            m.put("description", d.getDescription());
            m.put("category", d.getCategory());
            m.put("subjectId", d.getSubjectId());
            m.put("cardCount", cards.size());
            m.put("createdAt", d.getCreatedAt());
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/decks")
    public ResponseEntity<FlashcardDeck> createDeck(@Valid @RequestBody DeckRequest req) {
        FlashcardDeck d = new FlashcardDeck();
        d.setUserId(SecurityUtils.getCurrentUserId());
        d.setTitle(req.title().trim());
        d.setDescription(req.description());
        d.setCategory(req.category() != null && !req.category().isBlank() ? req.category() : "General");
        d.setSubjectId(req.subjectId());
        return ResponseEntity.status(HttpStatus.CREATED).body(deckRepository.save(d));
    }

    @DeleteMapping("/decks/{deckId}")
    public ResponseEntity<Map<String, String>> deleteDeck(@PathVariable Long deckId) {
        FlashcardDeck d = deckRepository.findByIdAndUserId(deckId, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Deck not found"));
        deckRepository.delete(d);
        return ResponseEntity.ok(Map.of("message", "Deck deleted"));
    }

    @GetMapping("/decks/{deckId}/cards")
    public ResponseEntity<List<Flashcard>> listCards(@PathVariable Long deckId) {
        deckRepository.findByIdAndUserId(deckId, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Deck not found"));
        return ResponseEntity.ok(cardRepository.findByDeckIdOrderByIdAsc(deckId));
    }

    @PostMapping("/decks/{deckId}/cards")
    public ResponseEntity<Flashcard> addCard(@PathVariable Long deckId, @Valid @RequestBody CardRequest req) {
        deckRepository.findByIdAndUserId(deckId, SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Deck not found"));
        Flashcard c = new Flashcard();
        c.setDeckId(deckId);
        c.setFrontText(req.frontText().trim());
        c.setBackText(req.backText().trim());
        c.setNextReviewAt(Instant.now().toString());
        return ResponseEntity.status(HttpStatus.CREATED).body(cardRepository.save(c));
    }

    @PutMapping("/cards/{cardId}")
    public ResponseEntity<Flashcard> updateCard(@PathVariable Long cardId, @Valid @RequestBody CardRequest req) {
        Flashcard c = cardRepository.findById(cardId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Flashcard not found"));
        deckRepository.findByIdAndUserId(c.getDeckId(), SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Access denied"));
        c.setFrontText(req.frontText().trim());
        c.setBackText(req.backText().trim());
        return ResponseEntity.ok(cardRepository.save(c));
    }

    @PostMapping("/cards/{cardId}/review")
    public ResponseEntity<Flashcard> reviewCard(@PathVariable Long cardId, @RequestBody ReviewRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        Flashcard c = cardRepository.findById(cardId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Flashcard not found"));
        deckRepository.findByIdAndUserId(c.getDeckId(), userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Access denied"));

        int q = Math.max(0, Math.min(5, req.quality()));
        double ef = c.getEaseFactor();
        int reps = c.getRepetitionCount();
        int interval = c.getIntervalDays();

        if (q < 3) {
            reps = 0;
            interval = 1;
        } else {
            if (reps == 0) interval = 1;
            else if (reps == 1) interval = 6;
            else interval = (int) Math.round(interval * ef);
            reps++;
        }
        ef = Math.max(1.3, ef + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02)));

        c.setRepetitionCount(reps);
        c.setEaseFactor(ef);
        c.setIntervalDays(interval);
        c.setLastReviewedAt(Instant.now().toString());
        c.setNextReviewAt(Instant.now().plus(interval, ChronoUnit.DAYS).toString());
        c = cardRepository.save(c);

        gamificationService.recordActivity(userId, 1, 0, 5);
        return ResponseEntity.ok(c);
    }

    @DeleteMapping("/cards/{cardId}")
    public ResponseEntity<Map<String, String>> deleteCard(@PathVariable Long cardId) {
        Flashcard c = cardRepository.findById(cardId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Flashcard not found"));
        deckRepository.findByIdAndUserId(c.getDeckId(), SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Access denied"));
        cardRepository.delete(c);
        return ResponseEntity.ok(Map.of("message", "Flashcard deleted"));
    }
}
