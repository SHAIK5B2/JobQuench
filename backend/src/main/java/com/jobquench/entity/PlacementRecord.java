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

@Entity @Table(name = "placement_records", uniqueConstraints = @UniqueConstraint(name = "uk_placement_student_company_role", columnNames = {"student_id", "company_id", "job_role"}))
@Getter @Setter @NoArgsConstructor
public class PlacementRecord extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_id")
    private Job job;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private JobApplication application;
    @Column(name = "job_role", nullable = false, length = 150)
    private String jobRole;
    @Column(name = "salary_package", precision = 10, scale = 2)
    private BigDecimal salaryPackage;
    @Column(name = "offer_date")
    private LocalDate offerDate;
    @Column(name = "joining_date")
    private LocalDate joiningDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlacementStatus status = PlacementStatus.OFFERED;
    @Column(length = 500)
    private String remarks;

    public boolean isPlaced() { return status == PlacementStatus.ACCEPTED || status == PlacementStatus.JOINED; }
}
