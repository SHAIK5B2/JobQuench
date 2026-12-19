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

@Entity @Table(name = "skills")
@Getter @Setter @NoArgsConstructor
public class Skill extends BaseEntity {
    @Column(nullable = false, unique = true, length = 80)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SkillCategory category = SkillCategory.TECHNICAL;
    public Skill(String name, SkillCategory category) { this.name = name; this.category = category; }
}
