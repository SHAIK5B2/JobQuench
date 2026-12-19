package com.jobquench.dto;

import com.jobquench.entity.PlacementRecord;
import com.jobquench.entity.enums.PlacementStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class PlacementDtos {
    private PlacementDtos() { }

    public record PlacementRequest(@NotNull Long studentId, @NotNull Long companyId, Long jobId,
                                   @NotBlank @Size(max = 150) String jobRole,
                                   @DecimalMin("0.0") @DecimalMax("1000.0") BigDecimal salaryPackage,
                                   LocalDate offerDate, LocalDate joiningDate, @NotNull PlacementStatus status,
                                   @Size(max = 500) String remarks) {
    }

    public record PlacementDto(Long id, Long studentId, String studentName, String registrationNumber, String departmentName,
                               Integer graduationYear, Long companyId, String companyName, Long jobId, String jobRole,
                               BigDecimal salaryPackage, LocalDate offerDate, LocalDate joiningDate, PlacementStatus status,
                               String remarks, LocalDateTime createdAt) {
        public static PlacementDto from(PlacementRecord p) {
            var s = p.getStudent();
            return new PlacementDto(p.getId(), s.getId(), s.getUser().getFullName(), s.getRegistrationNumber(),
                    s.getDepartment() == null ? null : s.getDepartment().getName(), s.getGraduationYear(),
                    p.getCompany().getId(), p.getCompany().getName(), p.getJob() == null ? null : p.getJob().getId(), p.getJobRole(),
                    p.getSalaryPackage(), p.getOfferDate(), p.getJoiningDate(), p.getStatus(), p.getRemarks(), p.getCreatedAt());
        }
    }
}
