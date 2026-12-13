package com.studyspark.repository;

import com.studyspark.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    List<AttendanceRecord> findByUserIdOrderByRecordDateDesc(Long userId);
    List<AttendanceRecord> findByUserIdAndSubjectIdOrderByRecordDateDesc(Long userId, Long subjectId);
    Optional<AttendanceRecord> findByIdAndUserId(Long id, Long userId);
}
