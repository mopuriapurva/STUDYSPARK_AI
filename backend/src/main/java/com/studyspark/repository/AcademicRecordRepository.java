package com.studyspark.repository;

import com.studyspark.entity.AcademicRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AcademicRecordRepository extends JpaRepository<AcademicRecord, Long> {
    List<AcademicRecord> findByUserIdOrderByRecordedDateDesc(Long userId);
    Optional<AcademicRecord> findByIdAndUserId(Long id, Long userId);
}
