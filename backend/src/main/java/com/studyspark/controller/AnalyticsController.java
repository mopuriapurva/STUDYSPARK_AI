package com.studyspark.controller;

import com.studyspark.entity.*;
import com.studyspark.repository.*;
import com.studyspark.security.SecurityUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final UserProfileRepository profileRepository;
    private final TaskRepository taskRepository;
    private final TimetableClassRepository timetableRepository;
    private final ExamRepository examRepository;
    private final SubjectRepository subjectRepository;
    private final FocusSessionRepository focusRepository;
    private final StudyStreakRepository streakRepository;
    private final QuizAttemptRepository quizAttemptRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final NotificationRepository notificationRepository;
    private final NoteRepository noteRepository;

    public AnalyticsController(
            UserProfileRepository profileRepository,
            TaskRepository taskRepository,
            TimetableClassRepository timetableRepository,
            ExamRepository examRepository,
            SubjectRepository subjectRepository,
            FocusSessionRepository focusRepository,
            StudyStreakRepository streakRepository,
            QuizAttemptRepository quizAttemptRepository,
            AcademicRecordRepository academicRecordRepository,
            NotificationRepository notificationRepository,
            NoteRepository noteRepository) {
        this.profileRepository = profileRepository;
        this.taskRepository = taskRepository;
        this.timetableRepository = timetableRepository;
        this.examRepository = examRepository;
        this.subjectRepository = subjectRepository;
        this.focusRepository = focusRepository;
        this.streakRepository = streakRepository;
        this.quizAttemptRepository = quizAttemptRepository;
        this.academicRecordRepository = academicRecordRepository;
        this.notificationRepository = notificationRepository;
        this.noteRepository = noteRepository;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<Map<String, Object>> dashboard() {
        Long userId = SecurityUtils.getCurrentUserId();
        String today = LocalDate.now().toString();
        int dow = LocalDate.now().getDayOfWeek().getValue();

        UserProfile profile = profileRepository.findByUserId(userId).orElse(new UserProfile());
        List<Task> allTasks = taskRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Task> todayTasks = allTasks.stream()
                .filter(t -> !"COMPLETED".equals(t.getStatus()) && (today.equals(t.getDueDate()) || t.getDueDate() == null))
                .limit(5)
                .toList();
        List<Task> pendingAssignments = allTasks.stream()
                .filter(t -> !"COMPLETED".equals(t.getStatus()) && "ASSIGNMENT".equals(t.getCategory()))
                .toList();
        long completedTasks = allTasks.stream().filter(t -> "COMPLETED".equals(t.getStatus())).count();
        long overdueTasks = allTasks.stream()
                .filter(t -> !"COMPLETED".equals(t.getStatus()) && t.getDueDate() != null && t.getDueDate().compareTo(today) < 0)
                .count();

        List<TimetableClass> todayClasses = timetableRepository.findByUserIdAndDayOfWeekOrderByStartTimeAsc(userId, dow);
        List<Exam> upcomingExams = examRepository.findByUserIdOrderByExamDateAsc(userId).stream()
                .filter(e -> e.getExamDate().compareTo(today) >= 0)
                .limit(5)
                .toList();

        StudyStreak todayStreak = streakRepository.findByUserIdAndStudyDate(userId, today).orElse(null);
        int todayMinutes = todayStreak != null ? todayStreak.getMinutesStudied() : 0;
        int goalMinutes = profile.getDailyStudyGoalMinutes() != null ? profile.getDailyStudyGoalMinutes() : 120;
        int dailyProgress = Math.min(100, goalMinutes > 0 ? (todayMinutes * 100 / goalMinutes) : 0);

        int taskScore = allTasks.isEmpty() ? 50 : (int) (completedTasks * 100 / allTasks.size());
        int productivityScore = Math.min(100, (dailyProgress + taskScore + Math.min(100, profile.getCurrentStreak() * 10)) / 3);

        long unreadNotifications = notificationRepository.countByUserIdAndIsRead(userId, 0);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("todayTasks", todayTasks);
        res.put("todayClasses", todayClasses);
        res.put("upcomingExams", upcomingExams);
        res.put("pendingAssignmentsCount", pendingAssignments.size());
        res.put("totalTasks", allTasks.size());
        res.put("completedTasks", completedTasks);
        res.put("overdueTasks", overdueTasks);
        res.put("todayStudyMinutes", todayMinutes);
        res.put("dailyGoalMinutes", goalMinutes);
        res.put("dailyProgressPercent", dailyProgress);
        res.put("productivityScore", productivityScore);
        res.put("currentStreak", profile.getCurrentStreak());
        res.put("xpPoints", profile.getXpPoints());
        res.put("level", profile.getLevel());
        res.put("unreadNotifications", unreadNotifications);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/performance")
    public ResponseEntity<Map<String, Object>> performance() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<StudyStreak> streaks = streakRepository.findByUserIdOrderByStudyDateDesc(userId);
        List<Subject> subjects = subjectRepository.findByUserIdOrderByNameAsc(userId);
        List<FocusSession> focusSessions = focusRepository.findByUserIdOrderByStartedAtDesc(userId);
        List<QuizAttempt> quizAttempts = quizAttemptRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<AcademicRecord> academicRecords = academicRecordRepository.findByUserIdOrderByRecordedDateDesc(userId);
        List<Exam> exams = examRepository.findByUserIdOrderByExamDateAsc(userId);

        // Last 7 days study minutes
        Map<String, StudyStreak> streakMap = new HashMap<>();
        streaks.forEach(s -> streakMap.put(s.getStudyDate(), s));
        List<Map<String, Object>> weeklyGraph = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            StudyStreak s = streakMap.get(d.toString());
            weeklyGraph.add(Map.of(
                    "date", d.toString(),
                    "day", d.getDayOfWeek().name().substring(0, 3),
                    "minutes", s != null ? s.getMinutesStudied() : 0,
                    "tasks", s != null ? s.getTasksCompleted() : 0
            ));
        }

        // Last 30 days study minutes
        List<Map<String, Object>> monthlyGraph = new ArrayList<>();
        for (int i = 29; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            StudyStreak s = streakMap.get(d.toString());
            monthlyGraph.add(Map.of(
                    "date", d.toString(),
                    "minutes", s != null ? s.getMinutesStudied() : 0
            ));
        }

        int totalFocusMinutes = focusSessions.stream().mapToInt(FocusSession::getActualMinutes).sum();
        double avgQuizScore = quizAttempts.isEmpty() ? 0.0
                : Math.round(quizAttempts.stream().mapToDouble(QuizAttempt::getPercentage).average().orElse(0.0) * 100.0) / 100.0;
        double avgExamReadiness = exams.isEmpty() ? 0.0
                : Math.round(exams.stream().mapToInt(Exam::getReadinessPercent).average().orElse(0.0) * 100.0) / 100.0;

        List<Map<String, Object>> subjectBreakdown = subjects.stream().map(s -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("name", s.getName());
            m.put("color", s.getColor());
            m.put("studiedMinutes", s.getStudiedMinutes());
            m.put("strengthScore", s.getStrengthScore());
            m.put("status", s.getStrengthScore() >= 70 ? "STRONG" : (s.getStrengthScore() >= 45 ? "MODERATE" : "NEEDS_FOCUS"));
            return m;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("weeklyGraph", weeklyGraph);
        res.put("monthlyGraph", monthlyGraph);
        res.put("totalStudyHours", Math.round((totalFocusMinutes / 60.0) * 10.0) / 10.0);
        res.put("totalFocusMinutes", totalFocusMinutes);
        res.put("averageQuizScore", avgQuizScore);
        res.put("examReadinessPercent", avgExamReadiness);
        res.put("subjectBreakdown", subjectBreakdown);
        res.put("streakHistory", streaks);
        res.put("academicRecords", academicRecords);
        res.put("quizAttempts", quizAttempts);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> globalSearch(@RequestParam("q") String query) {
        Long userId = SecurityUtils.getCurrentUserId();
        String q = query.trim().toLowerCase();
        List<Task> tasks = taskRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(t -> t.getTitle().toLowerCase().contains(q)
                        || (t.getDescription() != null && t.getDescription().toLowerCase().contains(q)))
                .toList();
        List<Note> notes = noteRepository.findByUserIdOrderByIsPinnedDescUpdatedAtDesc(userId).stream()
                .filter(n -> n.getTitle().toLowerCase().contains(q)
                        || n.getContent().toLowerCase().contains(q))
                .toList();
        List<Subject> subjects = subjectRepository.findByUserIdOrderByNameAsc(userId).stream()
                .filter(s -> s.getName().toLowerCase().contains(q)
                        || (s.getCode() != null && s.getCode().toLowerCase().contains(q)))
                .toList();
        return ResponseEntity.ok(Map.of(
                "tasks", tasks,
                "notes", notes,
                "subjects", subjects
        ));
    }
}
