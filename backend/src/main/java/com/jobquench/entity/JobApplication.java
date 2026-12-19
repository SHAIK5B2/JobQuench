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

@Entity @Table(name = "job_applications", uniqueConstraints = @UniqueConstraint(name = "uk_application_job_student", columnNames = {"job_id", "student_id"}),
        indexes = @Index(name = "idx_application_status", columnList = "status"))
@Getter @Setter @NoArgsConstructor
public class JobApplication extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false)
    private Job job;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id")
    private Resume resume;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ApplicationStatus status = ApplicationStatus.APPLIED;
    @Column(name = "cover_note", length = 1000)
    private String coverNote;
    @Column(name = "match_percentage")
    private Integer matchPercentage;
    @Column(name = "applied_at", nullable = false)
    private LocalDateTime appliedAt;
}
