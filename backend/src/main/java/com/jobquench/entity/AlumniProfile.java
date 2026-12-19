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

@Entity @Table(name = "alumni_profiles")
@Getter @Setter @NoArgsConstructor
public class AlumniProfile extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
    @Column(name = "graduation_year")
    private Integer graduationYear;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
    @Column(name = "current_company", length = 150)
    private String currentCompany;
    @Column(name = "current_job_role", length = 120)
    private String currentJobRole;
    @Column(length = 100)
    private String industry;
    @Column(name = "experience_years")
    private Integer experienceYears;
    @Column(name = "career_journey", columnDefinition = "TEXT")
    private String careerJourney;
    @Column(name = "interview_tips", columnDefinition = "TEXT")
    private String interviewTips;
    @Column(name = "linkedin_url", length = 255)
    private String linkedinUrl;
    @Column(name = "open_to_mentorship", nullable = false)
    private boolean openToMentorship = true;
    @ManyToMany
    @JoinTable(name = "alumni_skills", joinColumns = @JoinColumn(name = "alumni_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id"))
    private Set<Skill> skills = new HashSet<>();
}
