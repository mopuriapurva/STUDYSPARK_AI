package com.studyspark.repository;

import com.studyspark.entity.ExamSubject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamSubjectRepository extends JpaRepository<ExamSubject, Long> {
    List<ExamSubject> findByExamId(Long examId);
}
