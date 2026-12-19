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

@Entity @Table(name = "student_profiles", indexes = {
        @Index(name = "idx_student_grad_year", columnList = "graduation_year"),
        @Index(name = "idx_student_department", columnList = "department_id")})
@Getter @Setter @NoArgsConstructor
public class StudentProfile extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
    @Column(name = "registration_number", unique = true, length = 40)
    private String registrationNumber;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
    @Column(length = 80)
    private String degree;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_year_id")
    private AcademicYear academicYear;
    @Column(name = "graduation_year")
    private Integer graduationYear;
    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;
    @Column(name = "backlog_count", nullable = false)
    private Integer backlogCount = 0;
    @Column(name = "linkedin_url", length = 255)
    private String linkedinUrl;
    @Column(name = "github_url", length = 255)
    private String githubUrl;
    @Column(name = "portfolio_url", length = 255)
    private String portfolioUrl;
    @Column(name = "preferred_location", length = 120)
    private String preferredLocation;
    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_employment_type", length = 20)
    private EmploymentType preferredEmploymentType;
    @Column(name = "profile_completion", nullable = false)
    private Integer profileCompletion = 0;
    @Column(name = "placement_eligible", nullable = false)
    private boolean placementEligible = true;
    @Column(name = "eligibility_remarks", length = 500)
    private String eligibilityRemarks;

    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentSkill> skills = new ArrayList<>();
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentProject> projects = new ArrayList<>();
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentCertification> certifications = new ArrayList<>();
    @OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudentExperience> experiences = new ArrayList<>();
}
