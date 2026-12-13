package com.studyspark.repository;

import com.studyspark.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findByUserIdOrderByIsPinnedDescUpdatedAtDesc(Long userId);
    List<Note> findByUserIdAndIsPinnedOrderByUpdatedAtDesc(Long userId, Integer isPinned);
    Optional<Note> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
