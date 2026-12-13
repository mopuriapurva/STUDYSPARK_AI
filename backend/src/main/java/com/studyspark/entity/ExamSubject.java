package com.studyspark.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "exam_subjects")
public class ExamSubject extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id", nullable = false)
    private Long examId;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "exam_time")
    private String examTime;

    @Column(name = "syllabus_notes")
    private String syllabusNotes;

    @Column(name = "target_score")
    private Double targetScore;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }
    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
    public String getExamTime() { return examTime; }
    public void setExamTime(String examTime) { this.examTime = examTime; }
    public String getSyllabusNotes() { return syllabusNotes; }
    public void setSyllabusNotes(String syllabusNotes) { this.syllabusNotes = syllabusNotes; }
    public Double getTargetScore() { return targetScore; }
    public void setTargetScore(Double targetScore) { this.targetScore = targetScore; }
}
