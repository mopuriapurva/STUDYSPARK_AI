package com.studyspark.service;

import com.studyspark.entity.*;
import com.studyspark.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class GamificationService {

    private final UserProfileRepository profileRepository;
    private final StudyStreakRepository streakRepository;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;
    private final NotificationRepository notificationRepository;
    private final TaskRepository taskRepository;
    private final FocusSessionRepository focusSessionRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final NoteRepository noteRepository;

    public GamificationService(
            UserProfileRepository profileRepository,
            StudyStreakRepository streakRepository,
            AchievementRepository achievementRepository,
            UserAchievementRepository userAchievementRepository,
            NotificationRepository notificationRepository,
            TaskRepository taskRepository,
            FocusSessionRepository focusSessionRepository,
            QuizAttemptRepository quizAttemptRepository,
            NoteRepository noteRepository) {
        this.profileRepository = profileRepository;
        this.streakRepository = streakRepository;
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
        this.notificationRepository = notificationRepository;
        this.taskRepository = taskRepository;
        this.focusSessionRepository = focusSessionRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.noteRepository = noteRepository;
    }

    @Transactional
    public void recordActivity(Long userId, int minutesStudied, int tasksCompleted, int xpEarned) {
        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);
        if (profile == null) return;

        String today = LocalDate.now().toString();
        String yesterday = LocalDate.now().minusDays(1).toString();

        // Update streak
        if (!today.equals(profile.getLastStudyDate())) {
            if (yesterday.equals(profile.getLastStudyDate())) {
                profile.setCurrentStreak(profile.getCurrentStreak() + 1);
            } else {
                profile.setCurrentStreak(1);
            }
            if (profile.getCurrentStreak() > profile.getLongestStreak()) {
                profile.setLongestStreak(profile.getCurrentStreak());
            }
            profile.setLastStudyDate(today);
        }

        // Update XP and level (every 250 XP = 1 level)
        int newXp = profile.getXpPoints() + xpEarned;
        profile.setXpPoints(newXp);
        profile.setLevel(Math.max(1, (newXp / 250) + 1));
        profileRepository.save(profile);

        // Update daily study streak record
        StudyStreak streak = streakRepository.findByUserIdAndStudyDate(userId, today)
                .orElseGet(() -> {
                    StudyStreak s = new StudyStreak();
                    s.setUserId(userId);
                    s.setStudyDate(today);
                    return s;
                });
        streak.setMinutesStudied(streak.getMinutesStudied() + minutesStudied);
        streak.setTasksCompleted(streak.getTasksCompleted() + tasksCompleted);
        streak.setXpEarned(streak.getXpEarned() + xpEarned);
        streakRepository.save(streak);

        checkAndUnlockAchievements(userId, profile);
    }

    @Transactional
    public void checkAndUnlockAchievements(Long userId, UserProfile profile) {
        List<Achievement> all = achievementRepository.findAll();
        long completedTasks = taskRepository.countByUserIdAndStatus(userId, "COMPLETED");
        long focusCount = focusSessionRepository.countByUserIdAndCompleted(userId, 1);
        long quizCount = quizAttemptRepository.countByUserId(userId);
        long noteCount = noteRepository.countByUserId(userId);

        for (Achievement a : all) {
            if (userAchievementRepository.existsByUserIdAndAchievementId(userId, a.getId())) {
                continue;
            }
            boolean unlocked = switch (a.getCriteriaType()) {
                case "TASKS_COMPLETED" -> completedTasks >= a.getCriteriaValue();
                case "FOCUS_SESSIONS" -> focusCount >= a.getCriteriaValue();
                case "STREAK_DAYS" -> profile.getCurrentStreak() >= a.getCriteriaValue();
                case "QUIZZES_COMPLETED" -> quizCount >= a.getCriteriaValue();
                case "NOTES_CREATED" -> noteCount >= a.getCriteriaValue();
                default -> false;
            };
            if (unlocked) {
                UserAchievement ua = new UserAchievement();
                ua.setUserId(userId);
                ua.setAchievementId(a.getId());
                ua.setUnlockedAt(Instant.now().toString());
                userAchievementRepository.save(ua);

                profile.setXpPoints(profile.getXpPoints() + a.getXpReward());
                profile.setLevel(Math.max(1, (profile.getXpPoints() / 250) + 1));
                profileRepository.save(profile);

                Notification n = new Notification();
                n.setUserId(userId);
                n.setTitle("Achievement Unlocked: " + a.getTitle());
                n.setMessage(a.getDescription() + " (+" + a.getXpReward() + " XP)");
                n.setType("ACHIEVEMENT");
                notificationRepository.save(n);
            }
        }
    }
}
