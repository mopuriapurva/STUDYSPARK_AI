package com.studyspark.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "study_streaks")
public class StudyStreak {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "study_date", nullable = false)
    private String studyDate;

    @Column(name = "minutes_studied", nullable = false)
    private Integer minutesStudied = 0;

    @Column(name = "tasks_completed", nullable = false)
    private Integer tasksCompleted = 0;

    @Column(name = "xp_earned", nullable = false)
    private Integer xpEarned = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getStudyDate() { return studyDate; }
    public void setStudyDate(String studyDate) { this.studyDate = studyDate; }
    public Integer getMinutesStudied() { return minutesStudied; }
    public void setMinutesStudied(Integer minutesStudied) { this.minutesStudied = minutesStudied; }
    public Integer getTasksCompleted() { return tasksCompleted; }
    public void setTasksCompleted(Integer tasksCompleted) { this.tasksCompleted = tasksCompleted; }
    public Integer getXpEarned() { return xpEarned; }
    public void setXpEarned(Integer xpEarned) { this.xpEarned = xpEarned; }
}
