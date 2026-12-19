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

@Entity @Table(name = "alumni_opportunities")
@Getter @Setter @NoArgsConstructor
public class AlumniOpportunity extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alumni_id", nullable = false)
    private AlumniProfile alumni;
    @Column(nullable = false, length = 150)
    private String title;
    @Column(length = 150)
    private String company;
    @Column(length = 120)
    private String location;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "apply_url", length = 255)
    private String applyUrl;
}
