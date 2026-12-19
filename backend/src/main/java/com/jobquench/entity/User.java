package com.jobquench.entity;

import com.jobquench.entity.enums.*;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Entity @Table(name = "users", indexes = @Index(name = "idx_users_status", columnList = "status"))
@Getter @Setter @NoArgsConstructor
public class User extends BaseEntity {
    @Column(nullable = false, unique = true, length = 150)
    private String email;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;
    @Column(length = 20)
    private String phone;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();
    @Column(name = "activation_token", length = 100)
    private String activationToken;
    @Column(name = "reset_token", length = 100)
    private String resetToken;
    @Column(name = "reset_token_expiry")
    private LocalDateTime resetTokenExpiry;
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;
    @Column(name = "avatar_path", length = 255)
    private String avatarPath;
    /** Null is treated as "on" so accounts created before this column existed keep receiving e-mail. */
    @Column(name = "email_notifications")
    private Boolean emailNotifications;

    public boolean isEmailNotificationsEnabled() { return emailNotifications == null || emailNotifications; }
    public boolean hasAvatar() { return avatarPath != null && !avatarPath.isBlank(); }

    public boolean hasRole(RoleName r) { return roles.stream().anyMatch(x -> x.getName() == r); }
    public RoleName primaryRole() { return roles.stream().map(Role::getName).findFirst().orElse(null); }
}
