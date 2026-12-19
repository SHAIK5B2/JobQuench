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

@Entity @Table(name = "company_reviews")
@Getter @Setter @NoArgsConstructor
public class CompanyReview extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;
    @Column(name = "job_role", length = 120)
    private String jobRole;
    @Column(nullable = false)
    private Integer rating;
    @Column(name = "review_text", columnDefinition = "TEXT")
    private String reviewText;
    @Column(nullable = false)
    private boolean hidden = false;
    @Column(nullable = false)
    private boolean flagged = false;
    @Column(name = "moderation_note", length = 500)
    private String moderationNote;
    @OneToOne(mappedBy = "review", cascade = CascadeType.ALL, orphanRemoval = true)
    private InterviewExperience interviewExperience;
}
