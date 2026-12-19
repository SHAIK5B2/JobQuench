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

@Entity @Table(name = "student_experiences")
@Getter @Setter @NoArgsConstructor
public class StudentExperience extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExperienceType type = ExperienceType.INTERNSHIP;
    @Column(nullable = false, length = 150)
    private String organization;
    @Column(name = "job_role", nullable = false, length = 120)
    private String jobRole;
    @Column(name = "start_date")
    private LocalDate startDate;
    @Column(name = "end_date")
    private LocalDate endDate;
    @Column(columnDefinition = "TEXT")
    private String description;
}
