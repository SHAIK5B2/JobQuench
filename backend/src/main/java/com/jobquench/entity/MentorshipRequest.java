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

@Entity @Table(name = "mentorship_requests")
@Getter @Setter @NoArgsConstructor
public class MentorshipRequest extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_id", nullable = false)
    private AlumniProfile alumni;
    @Column(length = 1000)
    private String message;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MentorshipStatus status = MentorshipStatus.PENDING;
    @Column(name = "response_message", length = 1000)
    private String responseMessage;
    @Column(name = "responded_at")
    private LocalDateTime respondedAt;
}
