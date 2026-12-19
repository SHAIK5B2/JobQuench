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

@Entity @Table(name = "companies")
@Getter @Setter @NoArgsConstructor
public class Company extends BaseEntity {
    @Column(nullable = false, unique = true, length = 150)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(length = 100)
    private String industry;
    @Column(length = 255)
    private String website;
    @Column(length = 150)
    private String location;
    @Column(name = "company_email", length = 150)
    private String companyEmail;
    @Column(name = "contact_person", length = 120)
    private String contactPerson;
    @Column(name = "logo_path", length = 255)
    private String logoPath;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CompanyStatus status = CompanyStatus.PENDING;
    @Column(name = "verification_remarks", length = 500)
    private String verificationRemarks;
    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;
}
