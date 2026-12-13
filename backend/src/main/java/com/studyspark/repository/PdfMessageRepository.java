package com.studyspark.repository;

import com.studyspark.entity.PdfMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PdfMessageRepository extends JpaRepository<PdfMessage, Long> {
    List<PdfMessage> findByConversationIdOrderByIdAsc(Long conversationId);
}
