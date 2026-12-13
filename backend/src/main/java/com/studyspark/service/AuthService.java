package com.studyspark.service;

import com.studyspark.dto.AuthDtos.*;
import com.studyspark.entity.Notification;
import com.studyspark.entity.User;
import com.studyspark.entity.UserProfile;
import com.studyspark.exception.ApiException;
import com.studyspark.repository.NotificationRepository;
import com.studyspark.repository.UserProfileRepository;
import com.studyspark.repository.UserRepository;
import com.studyspark.security.JwtTokenProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuthenticationManager authenticationManager;
    private final SecureRandom random = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            UserProfileRepository profileRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse signup(SignupRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        User user = new User();
        user.setEmail(request.email().trim().toLowerCase());
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole("STUDENT");
        user.setIsActive(1);
        user = userRepository.save(user);

        UserProfile profile = new UserProfile();
        profile.setUserId(user.getId());
        profile = profileRepository.save(profile);

        Notification welcome = new Notification();
        welcome.setUserId(user.getId());
        welcome.setTitle("Welcome to StudySpark!");
        welcome.setMessage("Plan Smart. Study Better. Achieve More. Start by adding your subjects and tasks.");
        welcome.setType("SYSTEM");
        notificationRepository.save(welcome);

        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(token, toUserSummary(user, profile));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        UserProfile profile = profileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserProfile p = new UserProfile();
                    p.setUserId(user.getId());
                    return profileRepository.save(p);
                });

        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(token, toUserSummary(user, profile));
    }

    @Transactional
    public Map<String, String> forgotPassword(ForgotPasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found with that email"));

        String otp = String.format("%06d", random.nextInt(1_000_000));
        user.setOtpCode(otp);
        user.setOtpExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES).toString());
        userRepository.save(user);

        // In production, send OTP via SMTP/SMS. Returning devOtp in response for local testing.
        return Map.of(
                "message", "OTP generated and valid for 15 minutes",
                "devOtp", otp
        );
    }

    public Map<String, Boolean> verifyOtp(VerifyOtpRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        validateOtp(user, request.otp());
        return Map.of("valid", true);
    }

    @Transactional
    public Map<String, String> resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        validateOtp(user, request.otp());

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setOtpCode(null);
        user.setOtpExpiresAt(null);
        userRepository.save(user);

        return Map.of("message", "Password has been reset successfully");
    }

    private void validateOtp(User user, String otp) {
        if (user.getOtpCode() == null || !user.getOtpCode().equals(otp.trim())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid OTP code");
        }
        if (user.getOtpExpiresAt() == null || Instant.now().isAfter(Instant.parse(user.getOtpExpiresAt()))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP has expired");
        }
    }

    public static UserSummary toUserSummary(User user, UserProfile profile) {
        return new UserSummary(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                profile.getAvatarUrl(),
                profile.getBio(),
                profile.getInstitution(),
                profile.getGradeOrSemester(),
                profile.getTargetExam(),
                profile.getDailyStudyGoalMinutes(),
                profile.getXpPoints(),
                profile.getLevel(),
                profile.getCurrentStreak(),
                profile.getLongestStreak(),
                profile.getLanguage(),
                profile.getThemeMode(),
                profile.getAccentColor(),
                profile.getNotificationsEnabled() == 1
        );
    }
}
