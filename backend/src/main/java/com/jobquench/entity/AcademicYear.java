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

@Entity @Table(name = "academic_years")
@Getter @Setter @NoArgsConstructor
public class AcademicYear extends BaseEntity {
    @Column(nullable = false, unique = true, length = 20)
    private String label;
    @Column(name = "start_year", nullable = false)
    private int startYear;
    @Column(name = "end_year", nullable = false)
    private int endYear;
    @Column(name = "is_current", nullable = false)
    private boolean current;
}
