package com.studyspark.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "user_profiles")
public class UserProfile extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, unique = true)
    private Long userId;

    @Column(name = "avatar_url")
    private String avatarUrl;

    private String bio;
    private String institution;

    @Column(name = "grade_or_semester")
    private String gradeOrSemester;

    @Column(name = "target_exam")
    private String targetExam;

    @Column(name = "daily_study_goal_minutes", nullable = false)
    private Integer dailyStudyGoalMinutes = 120;

    @Column(name = "xp_points", nullable = false)
    private Integer xpPoints = 0;

    @Column(nullable = false)
    private Integer level = 1;

    @Column(name = "current_streak", nullable = false)
    private Integer currentStreak = 0;

    @Column(name = "longest_streak", nullable = false)
    private Integer longestStreak = 0;

    @Column(name = "last_study_date")
    private String lastStudyDate;

    @Column(nullable = false)
    private String language = "en";

    @Column(name = "theme_mode", nullable = false)
    private String themeMode = "light";

    @Column(name = "accent_color", nullable = false)
    private String accentColor = "#6C63FF";

    @Column(name = "notifications_enabled", nullable = false)
    private Integer notificationsEnabled = 1;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getInstitution() { return institution; }
    public void setInstitution(String institution) { this.institution = institution; }
    public String getGradeOrSemester() { return gradeOrSemester; }
    public void setGradeOrSemester(String gradeOrSemester) { this.gradeOrSemester = gradeOrSemester; }
    public String getTargetExam() { return targetExam; }
    public void setTargetExam(String targetExam) { this.targetExam = targetExam; }
    public Integer getDailyStudyGoalMinutes() { return dailyStudyGoalMinutes; }
    public void setDailyStudyGoalMinutes(Integer dailyStudyGoalMinutes) { this.dailyStudyGoalMinutes = dailyStudyGoalMinutes; }
    public Integer getXpPoints() { return xpPoints; }
    public void setXpPoints(Integer xpPoints) { this.xpPoints = xpPoints; }
    public Integer getLevel() { return level; }
    public void setLevel(Integer level) { this.level = level; }
    public Integer getCurrentStreak() { return currentStreak; }
    public void setCurrentStreak(Integer currentStreak) { this.currentStreak = currentStreak; }
    public Integer getLongestStreak() { return longestStreak; }
    public void setLongestStreak(Integer longestStreak) { this.longestStreak = longestStreak; }
    public String getLastStudyDate() { return lastStudyDate; }
    public void setLastStudyDate(String lastStudyDate) { this.lastStudyDate = lastStudyDate; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getThemeMode() { return themeMode; }
    public void setThemeMode(String themeMode) { this.themeMode = themeMode; }
    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }
    public Integer getNotificationsEnabled() { return notificationsEnabled; }
    public void setNotificationsEnabled(Integer notificationsEnabled) { this.notificationsEnabled = notificationsEnabled; }
}
