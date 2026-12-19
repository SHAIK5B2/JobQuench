package com.jobquench.dto;

import com.jobquench.entity.User;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.RoleName;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class AuthDtos {
    private AuthDtos() { }

    public static final String PASSWORD_RULE = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$";
    public static final String PASSWORD_MESSAGE = "Password must be 8-72 characters and contain at least one letter and one digit";

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String password,
            @Pattern(regexp = "^([0-9+\\-\\s()]{7,20})?$", message = "Invalid phone number") String phone,
            @NotNull RoleName role,
            @Size(max = 40) String registrationNumber,
            Long departmentId,
            @Min(2000) @Max(2100) Integer graduationYear,
            @Size(max = 150) String companyName,
            @Size(max = 150) String currentCompany,
            @Size(max = 120) String currentJobRole) {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password, RoleName role) {
    }

    public record UserSummary(Long id, String email, String fullName, String phone, AccountStatus status,
                              List<String> roles, LocalDateTime lastLoginAt, LocalDateTime createdAt,
                              boolean hasAvatar, boolean emailNotifications) {
        public static UserSummary from(User u) {
            return new UserSummary(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getStatus(),
                    u.getRoles().stream().map(r -> r.getName().name()).sorted().toList(), u.getLastLoginAt(), u.getCreatedAt(),
                    u.hasAvatar(), u.isEmailNotificationsEnabled());
        }
    }

    public record GoogleLoginRequest(@NotBlank String credential) {
    }

    public record GoogleConfig(boolean enabled, String clientId) {
    }

    /** Returned with HTTP 404 when a verified Google account has no JobQuench account yet. */
    public record GoogleSignupHint(String message, String email, String fullName) {
    }

    public record AuthResponse(String token, String tokenType, long expiresInMs, UserSummary user) {
    }

    public record RegisterResponse(String message, boolean requiresActivation) {
    }

    public record ForgotPasswordRequest(@NotBlank @Email String email) {
    }

    public record ResetPasswordRequest(@NotBlank String token,
                                       @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword) {
    }

    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Pattern(regexp = PASSWORD_RULE, message = PASSWORD_MESSAGE) String newPassword) {
    }

    public record PreferencesRequest(boolean emailNotifications) {
    }

    public record UpdateAccountRequest(@NotBlank @Size(max = 120) String fullName,
                                       @Pattern(regexp = "^([0-9+\\-\\s()]{7,20})?$", message = "Invalid phone number") String phone) {
    }
}
