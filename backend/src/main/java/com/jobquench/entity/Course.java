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

@Entity @Table(name = "courses")
@Getter @Setter @NoArgsConstructor
public class Course extends BaseEntity {
    @Column(nullable = false, length = 200)
    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CourseCategory category;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "skill_id")
    private Skill skill;
    @Column(name = "course_url", length = 400)
    private String courseUrl;
    @Column(name = "duration_hours")
    private Integer durationHours;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CourseLevel difficulty = CourseLevel.BEGINNER;
    @Column(length = 120)
    private String instructor;
    @Column(name = "career_relevance", length = 500)
    private String careerRelevance;
    @Column(name = "total_lessons", nullable = false)
    private Integer totalLessons = 10;
    @Column(nullable = false)
    private boolean active = true;
}
