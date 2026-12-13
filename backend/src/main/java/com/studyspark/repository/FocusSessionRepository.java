package com.studyspark.repository;

import com.studyspark.entity.FocusSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FocusSessionRepository extends JpaRepository<FocusSession, Long> {
    List<FocusSession> findByUserIdOrderByStartedAtDesc(Long userId);
    Optional<FocusSession> findByIdAndUserId(Long id, Long userId);
    long countByUserIdAndCompleted(Long userId, Integer completed);
}
