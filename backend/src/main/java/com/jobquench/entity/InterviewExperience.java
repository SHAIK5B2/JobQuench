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

@Entity @Table(name = "interview_experiences")
@Getter @Setter @NoArgsConstructor
public class InterviewExperience extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "review_id", nullable = false, unique = true)
    private CompanyReview review;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private InterviewDifficulty difficulty = InterviewDifficulty.MEDIUM;
    @Column(name = "technical_questions", columnDefinition = "TEXT")
    private String technicalQuestions;
    @Column(name = "hr_experience", columnDefinition = "TEXT")
    private String hrExperience;
    @Column(name = "experience_text", columnDefinition = "TEXT")
    private String experienceText;
}
