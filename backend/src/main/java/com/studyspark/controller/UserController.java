package com.studyspark.controller;

import com.studyspark.dto.AuthDtos.*;
import com.studyspark.entity.Achievement;
import com.studyspark.entity.User;
import com.studyspark.entity.UserAchievement;
import com.studyspark.entity.UserProfile;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.AchievementRepository;
import com.studyspark.repository.UserAchievementRepository;
import com.studyspark.repository.UserProfileRepository;
import com.studyspark.repository.UserRepository;
import com.studyspark.security.SecurityUtils;
import com.studyspark.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final AchievementRepository achievementRepository;
    private final UserAchievementRepository userAchievementRepository;

    public UserController(
            UserRepository userRepository,
            UserProfileRepository profileRepository,
            AchievementRepository achievementRepository,
            UserAchievementRepository userAchievementRepository) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.achievementRepository = achievementRepository;
        this.userAchievementRepository = userAchievementRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<UserSummary> getCurrentUser() {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile not found"));
        return ResponseEntity.ok(AuthService.toUserSummary(user, profile));
    }

    @PutMapping("/me")
    @Transactional
    public ResponseEntity<UserSummary> updateProfile(@RequestBody UpdateProfileRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Profile not found"));

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
            userRepository.save(user);
        }
        if (request.avatarUrl() != null) profile.setAvatarUrl(request.avatarUrl());
        if (request.bio() != null) profile.setBio(request.bio());
        if (request.institution() != null) profile.setInstitution(request.institution());
        if (request.gradeOrSemester() != null) profile.setGradeOrSemester(request.gradeOrSemester());
        if (request.targetExam() != null) profile.setTargetExam(request.targetExam());
        if (request.dailyStudyGoalMinutes() != null) profile.setDailyStudyGoalMinutes(request.dailyStudyGoalMinutes());
        if (request.language() != null) profile.setLanguage(request.language());
        if (request.themeMode() != null) profile.setThemeMode(request.themeMode());
        if (request.accentColor() != null) profile.setAccentColor(request.accentColor());
        if (request.notificationsEnabled() != null) profile.setNotificationsEnabled(request.notificationsEnabled() ? 1 : 0);

        profile = profileRepository.save(profile);
        return ResponseEntity.ok(AuthService.toUserSummary(user, profile));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<Map<String, Object>>> getLeaderboard() {
        List<UserProfile> top = profileRepository.findTop20ByOrderByXpPointsDesc();
        List<Map<String, Object>> result = new ArrayList<>();
        int rank = 1;
        for (UserProfile p : top) {
            User u = userRepository.findById(p.getUserId()).orElse(null);
            if (u == null) continue;
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("rank", rank++);
            entry.put("userId", u.getId());
            entry.put("fullName", u.getFullName());
            entry.put("xpPoints", p.getXpPoints());
            entry.put("level", p.getLevel());
            entry.put("currentStreak", p.getCurrentStreak());
            result.add(entry);
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/achievements")
    public ResponseEntity<List<Map<String, Object>>> getAchievements() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<Achievement> all = achievementRepository.findAll();
        Map<Long, String> unlockedMap = new HashMap<>();
        for (UserAchievement ua : userAchievementRepository.findByUserId(userId)) {
            unlockedMap.put(ua.getAchievementId(), ua.getUnlockedAt());
        }
        List<Map<String, Object>> res = new ArrayList<>();
        for (Achievement a : all) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("code", a.getCode());
            m.put("title", a.getTitle());
            m.put("description", a.getDescription());
            m.put("icon", a.getIcon());
            m.put("xpReward", a.getXpReward());
            m.put("unlocked", unlockedMap.containsKey(a.getId()));
            m.put("unlockedAt", unlockedMap.get(a.getId()));
            res.add(m);
        }
        return ResponseEntity.ok(res);
    }
}
