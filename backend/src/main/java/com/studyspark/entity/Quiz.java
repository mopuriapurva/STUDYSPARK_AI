package com.studyspark.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "quizzes")
public class Quiz extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(nullable = false)
    private String title;

    private String description;

    @Column(nullable = false)
    private String difficulty = "MEDIUM";

    @Column(name = "time_limit_minutes", nullable = false)
    private Integer timeLimitMinutes = 15;

    @Column(name = "is_mock_test", nullable = false)
    private Integer isMockTest = 0;

    @Column(name = "is_ai_generated", nullable = false)
    private Integer isAiGenerated = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public Integer getTimeLimitMinutes() { return timeLimitMinutes; }
    public void setTimeLimitMinutes(Integer timeLimitMinutes) { this.timeLimitMinutes = timeLimitMinutes; }
    public Integer getIsMockTest() { return isMockTest; }
    public void setIsMockTest(Integer isMockTest) { this.isMockTest = isMockTest; }
    public Integer getIsAiGenerated() { return isAiGenerated; }
    public void setIsAiGenerated(Integer isAiGenerated) { this.isAiGenerated = isAiGenerated; }
}
