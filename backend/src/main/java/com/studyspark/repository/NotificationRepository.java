package com.studyspark.repository;

import com.studyspark.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    long countByUserIdAndIsRead(Long userId, Integer isRead);
    Optional<Notification> findByIdAndUserId(Long id, Long userId);
}
