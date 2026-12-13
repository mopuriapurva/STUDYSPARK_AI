package com.studyspark.repository;

import com.studyspark.entity.UploadedDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UploadedDocumentRepository extends JpaRepository<UploadedDocument, Long> {
    List<UploadedDocument> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<UploadedDocument> findByIdAndUserId(Long id, Long userId);
}
