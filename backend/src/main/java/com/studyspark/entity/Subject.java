package com.studyspark.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "subjects")
public class Subject extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String name;

    private String code;

    @Column(nullable = false)
    private String color = "#6C63FF";

    private String instructor;

    @Column(name = "target_hours", nullable = false)
    private Integer targetHours = 40;

    @Column(name = "studied_minutes", nullable = false)
    private Integer studiedMinutes = 0;

    @Column(name = "strength_score", nullable = false)
    private Double strengthScore = 50.0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    public String getInstructor() { return instructor; }
    public void setInstructor(String instructor) { this.instructor = instructor; }
    public Integer getTargetHours() { return targetHours; }
    public void setTargetHours(Integer targetHours) { this.targetHours = targetHours; }
    public Integer getStudiedMinutes() { return studiedMinutes; }
    public void setStudiedMinutes(Integer studiedMinutes) { this.studiedMinutes = studiedMinutes; }
    public Double getStrengthScore() { return strengthScore; }
    public void setStrengthScore(Double strengthScore) { this.strengthScore = strengthScore; }
}
