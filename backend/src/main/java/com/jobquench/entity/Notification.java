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

@Entity @Table(name = "notifications", indexes = @Index(name = "idx_notification_user_read", columnList = "user_id, is_read"))
@Getter @Setter @NoArgsConstructor
public class Notification extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationType type = NotificationType.SYSTEM;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(length = 1000)
    private String message;
    @Column(length = 255)
    private String link;
    @Column(name = "is_read", nullable = false)
    private boolean read = false;
}
