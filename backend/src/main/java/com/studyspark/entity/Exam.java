package com.studyspark.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "exams")
public class Exam extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String title;

    @Column(name = "exam_date", nullable = false)
    private String examDate;

    private String description;

    @Column(name = "readiness_percent", nullable = false)
    private Integer readinessPercent = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getExamDate() { return examDate; }
    public void setExamDate(String examDate) { this.examDate = examDate; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getReadinessPercent() { return readinessPercent; }
    public void setReadinessPercent(Integer readinessPercent) { this.readinessPercent = readinessPercent; }
}
