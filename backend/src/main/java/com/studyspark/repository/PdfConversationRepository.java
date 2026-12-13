package com.studyspark.repository;

import com.studyspark.entity.PdfConversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PdfConversationRepository extends JpaRepository<PdfConversation, Long> {
    List<PdfConversation> findByUserIdOrderByUpdatedAtDesc(Long userId);
    Optional<PdfConversation> findByIdAndUserId(Long id, Long userId);
}
