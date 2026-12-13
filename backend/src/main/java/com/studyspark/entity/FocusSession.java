package com.studyspark.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "focus_sessions")
public class FocusSession extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "session_type", nullable = false)
    private String sessionType = "POMODORO";

    @Column(name = "planned_minutes", nullable = false)
    private Integer plannedMinutes = 25;

    @Column(name = "actual_minutes", nullable = false)
    private Integer actualMinutes = 0;

    @Column(name = "tree_type", nullable = false)
    private String treeType = "OAK";

    @Column(name = "tree_stage", nullable = false)
    private String treeStage = "SEED";

    @Column(name = "distractions_count", nullable = false)
    private Integer distractionsCount = 0;

    @Column(nullable = false)
    private Integer completed = 0;

    @Column(name = "started_at", nullable = false)
    private String startedAt;

    @Column(name = "ended_at")
    private String endedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public String getSessionType() { return sessionType; }
    public void setSessionType(String sessionType) { this.sessionType = sessionType; }
    public Integer getPlannedMinutes() { return plannedMinutes; }
    public void setPlannedMinutes(Integer plannedMinutes) { this.plannedMinutes = plannedMinutes; }
    public Integer getActualMinutes() { return actualMinutes; }
    public void setActualMinutes(Integer actualMinutes) { this.actualMinutes = actualMinutes; }
    public String getTreeType() { return treeType; }
    public void setTreeType(String treeType) { this.treeType = treeType; }
    public String getTreeStage() { return treeStage; }
    public void setTreeStage(String treeStage) { this.treeStage = treeStage; }
    public Integer getDistractionsCount() { return distractionsCount; }
    public void setDistractionsCount(Integer distractionsCount) { this.distractionsCount = distractionsCount; }
    public Integer getCompleted() { return completed; }
    public void setCompleted(Integer completed) { this.completed = completed; }
    public String getStartedAt() { return startedAt; }
    public void setStartedAt(String startedAt) { this.startedAt = startedAt; }
    public String getEndedAt() { return endedAt; }
    public void setEndedAt(String endedAt) { this.endedAt = endedAt; }
}
