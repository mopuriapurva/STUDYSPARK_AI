package com.studyspark.repository;

import com.studyspark.entity.SyllabusTopic;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SyllabusTopicRepository extends JpaRepository<SyllabusTopic, Long> {
    List<SyllabusTopic> findByChapterIdOrderByIdAsc(Long chapterId);
}
