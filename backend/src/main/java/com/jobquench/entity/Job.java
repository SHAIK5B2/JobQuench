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

@Entity @Table(name = "jobs", indexes = {
        @Index(name = "idx_jobs_status", columnList = "status"),
        @Index(name = "idx_jobs_deadline", columnList = "application_deadline")})
@Getter @Setter @NoArgsConstructor
public class Job extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "posted_by", nullable = false)
    private User postedBy;
    @Column(nullable = false, length = 150)
    private String title;
    @Column(columnDefinition = "TEXT", nullable = false)
    private String description;
    @Column(columnDefinition = "TEXT")
    private String responsibilities;
    @Column(name = "required_qualification", length = 255)
    private String requiredQualification;
    @Column(name = "min_cgpa", precision = 4, scale = 2)
    private BigDecimal minCgpa;
    @Column(name = "max_backlogs")
    private Integer maxBacklogs;
    @Column(name = "graduation_year")
    private Integer graduationYear;
    @Column(length = 150)
    private String location;
    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 20)
    private EmploymentType employmentType = EmploymentType.FULL_TIME;
    @Column(name = "salary_package", precision = 10, scale = 2)
    private BigDecimal salaryPackage;
    @Column(name = "application_deadline", nullable = false)
    private LocalDateTime applicationDeadline;
    @Column(nullable = false)
    private Integer vacancies = 1;
    @Column(name = "interview_process", columnDefinition = "TEXT")
    private String interviewProcess;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private JobStatus status = JobStatus.DRAFT;
    @Column(name = "review_remarks", length = 500)
    private String reviewRemarks;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
    @Column(name = "deadline_notified", nullable = false)
    private boolean deadlineNotified = false;
    @ManyToMany
    @JoinTable(name = "job_required_skills", joinColumns = @JoinColumn(name = "job_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id"))
    private Set<Skill> requiredSkills = new HashSet<>();
    @ManyToMany
    @JoinTable(name = "job_eligible_departments", joinColumns = @JoinColumn(name = "job_id"),
            inverseJoinColumns = @JoinColumn(name = "department_id"))
    private Set<Department> eligibleDepartments = new HashSet<>();
}
