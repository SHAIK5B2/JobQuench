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

@Entity @Table(name = "placement_drives")
@Getter @Setter @NoArgsConstructor
public class PlacementDrive extends BaseEntity {
    @Column(nullable = false, length = 150)
    private String name;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private Company company;
    @Column(name = "job_role", length = 120)
    private String jobRole;
    @Enumerated(EnumType.STRING)
    @Column(name = "drive_type", nullable = false, length = 30)
    private DriveType driveType = DriveType.PLACEMENT_DRIVE;
    @Column(name = "drive_date", nullable = false)
    private LocalDate driveDate;
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;
    @Column(name = "end_time")
    private LocalTime endTime;
    @Column(length = 200)
    private String venue;
    @Column(name = "min_cgpa", precision = 4, scale = 2)
    private BigDecimal minCgpa;
    @Column(name = "max_backlogs")
    private Integer maxBacklogs;
    @Column(name = "graduation_year")
    private Integer graduationYear;
    @Column(name = "eligibility_notes", length = 500)
    private String eligibilityNotes;
    @Column(name = "registration_deadline")
    private LocalDateTime registrationDeadline;
    @Column(columnDefinition = "TEXT")
    private String description;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
