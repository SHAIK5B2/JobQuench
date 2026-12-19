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

@Entity @Table(name = "survey_options")
@Getter @Setter @NoArgsConstructor
public class SurveyOption extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private SurveyQuestion question;
    @Column(name = "option_text", nullable = false, length = 255)
    private String optionText;
    @Column(name = "order_index", nullable = false)
    private Integer orderIndex = 0;
}
