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

@Entity @Table(name = "student_certifications")
@Getter @Setter @NoArgsConstructor
public class StudentCertification extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(length = 150)
    private String issuer;
    @Column(name = "issue_date")
    private LocalDate issueDate;
    @Column(name = "credential_url", length = 255)
    private String credentialUrl;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private Document document;
}
