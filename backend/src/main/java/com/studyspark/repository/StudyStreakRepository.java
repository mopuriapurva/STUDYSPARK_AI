package com.studyspark.repository;

import com.studyspark.entity.StudyStreak;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudyStreakRepository extends JpaRepository<StudyStreak, Long> {
    List<StudyStreak> findByUserIdOrderByStudyDateDesc(Long userId);
    Optional<StudyStreak> findByUserIdAndStudyDate(Long userId, String studyDate);
}
