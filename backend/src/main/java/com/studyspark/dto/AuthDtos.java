package com.studyspark.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record SignupRequest(
            @NotBlank(message = "Full name is required") String fullName,
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "Password is required") @Size(min = 6, message = "Password must be at least 6 characters") String password
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "Password is required") String password
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email
    ) {}

    public record VerifyOtpRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "OTP is required") String otp
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
            @NotBlank(message = "OTP is required") String otp,
            @NotBlank(message = "New password is required") @Size(min = 6, message = "Password must be at least 6 characters") String newPassword
    ) {}

    public record UserSummary(
            Long id,
            String email,
            String fullName,
            String role,
            String avatarUrl,
            String bio,
            String institution,
            String gradeOrSemester,
            String targetExam,
            Integer dailyStudyGoalMinutes,
            Integer xpPoints,
            Integer level,
            Integer currentStreak,
            Integer longestStreak,
            String language,
            String themeMode,
            String accentColor,
            Boolean notificationsEnabled
    ) {}

    public record AuthResponse(
            String token,
            UserSummary user
    ) {}

    public record UpdateProfileRequest(
            String fullName,
            String avatarUrl,
            String bio,
            String institution,
            String gradeOrSemester,
            String targetExam,
            Integer dailyStudyGoalMinutes,
            String language,
            String themeMode,
            String accentColor,
            Boolean notificationsEnabled
    ) {}
}
