package com.jobquench.dto;

import com.jobquench.entity.AuditLog;
import com.jobquench.entity.User;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.RoleName;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AdminDtos {
    private AdminDtos() { }

    public record AdminUserDto(Long id, String email, String fullName, String phone, AccountStatus status, List<RoleName> roles,
                               LocalDateTime lastLoginAt, LocalDateTime createdAt) {
        public static AdminUserDto from(User u) {
            return new AdminUserDto(u.getId(), u.getEmail(), u.getFullName(), u.getPhone(), u.getStatus(),
                    u.getRoles().stream().map(r -> r.getName()).sorted().toList(), u.getLastLoginAt(), u.getCreatedAt());
        }
    }

    public record CreateUserRequest(@NotBlank @Email @Size(max = 150) String email, @NotBlank @Size(max = 120) String fullName,
                                    @Pattern(regexp = "^([0-9+\\-\\s()]{7,20})?$", message = "Invalid phone number") String phone,
                                    @NotBlank @Pattern(regexp = AuthDtos.PASSWORD_RULE, message = AuthDtos.PASSWORD_MESSAGE) String password,
                                    @NotNull RoleName role) {
    }

    public record UpdateUserRequest(@NotBlank @Size(max = 120) String fullName,
                                    @Pattern(regexp = "^([0-9+\\-\\s()]{7,20})?$", message = "Invalid phone number") String phone) {
    }

    public record StatusRequest(@NotNull AccountStatus status) {
    }

    public record RolesRequest(@NotEmpty Set<RoleName> roles) {
    }

    public record ResetPasswordByAdminRequest(@NotBlank @Pattern(regexp = AuthDtos.PASSWORD_RULE, message = AuthDtos.PASSWORD_MESSAGE) String newPassword) {
    }

    public record DepartmentRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String name, Boolean active) {
    }

    public record AcademicYearRequest(@NotBlank @Size(max = 20) String label, @Min(1990) @Max(2100) int startYear,
                                      @Min(1990) @Max(2100) int endYear, boolean current) {
    }

    public record SettingsRequest(@NotNull Map<String, String> values) {
    }

    public record AuditLogDto(Long id, Long userId, String userEmail, String action, String entityType, Long entityId, String details,
                              String ipAddress, LocalDateTime createdAt) {
        public static AuditLogDto from(AuditLog a) {
            return new AuditLogDto(a.getId(), a.getUserId(), a.getUserEmail(), a.getAction(), a.getEntityType(), a.getEntityId(), a.getDetails(),
                    a.getIpAddress(), a.getCreatedAt());
        }
    }

    public record SystemStats(long totalUsers, long activeUsers, Map<String, Long> usersByRole, long students, long companies,
                              long pendingCompanies, long jobs, long openJobs, long applications, long placements, long drives,
                              long interviews, long courses, long flaggedReviews, long auditEntries) {
    }

    public record BackupInfo(String name, long sizeBytes, LocalDateTime createdAt) {
    }

    public record RestoreRequest(@NotBlank String name, @NotBlank String confirm) {
    }
}
