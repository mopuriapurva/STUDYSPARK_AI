package com.studyspark.repository;

import com.studyspark.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Task> findByUserIdAndStatusOrderByDueDateAsc(Long userId, String status);
    Optional<Task> findByIdAndUserId(Long id, Long userId);
    long countByUserIdAndStatus(Long userId, String status);
}
