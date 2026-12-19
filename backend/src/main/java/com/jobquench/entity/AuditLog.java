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

@Entity @Table(name = "audit_logs", indexes = @Index(name = "idx_audit_created", columnList = "created_at"))
@Getter @Setter @NoArgsConstructor
public class AuditLog extends BaseEntity {
    @Column(name = "user_id")
    private Long userId;
    @Column(name = "user_email", length = 150)
    private String userEmail;
    @Column(nullable = false, length = 80)
    private String action;
    @Column(name = "entity_type", length = 60)
    private String entityType;
    @Column(name = "entity_id")
    private Long entityId;
    @Column(length = 1000)
    private String details;
    @Column(name = "ip_address", length = 60)
    private String ipAddress;
}
