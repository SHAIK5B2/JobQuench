package com.jobquench.dto;

import com.jobquench.entity.Company;
import com.jobquench.entity.RecruiterProfile;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.CompanyStatus;
import com.jobquench.entity.enums.JobStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class CompanyDtos {
    private CompanyDtos() { }

    public record CompanyRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 4000) String description,
            @Size(max = 100) String industry,
            @Pattern(regexp = "^(https?://\\S+)?$", message = "Website must be a valid http(s) URL") @Size(max = 255) String website,
            @Size(max = 150) String location,
            @Email @Size(max = 150) String companyEmail,
            @Size(max = 120) String contactPerson) {
    }

    public record VerifyCompanyRequest(@NotNull Boolean approved, @Size(max = 500) String remarks) {
    }

    public record AssignRecruiterRequest(Long companyId) {
    }

    public record RecruiterStatusRequest(@NotNull AccountStatus status) {
    }

    public record CompanyDto(Long id, String name, String description, String industry, String website, String location,
                             String companyEmail, String contactPerson, String logoUrl, CompanyStatus status,
                             String verificationRemarks, long recruiterCount, long jobCount, LocalDateTime createdAt) {
        public static CompanyDto from(Company c, long recruiterCount, long jobCount) {
            return new CompanyDto(c.getId(), c.getName(), c.getDescription(), c.getIndustry(), c.getWebsite(), c.getLocation(),
                    c.getCompanyEmail(), c.getContactPerson(), c.getLogoPath() == null ? null : "/api/companies/" + c.getId() + "/logo",
                    c.getStatus(), c.getVerificationRemarks(), recruiterCount, jobCount, c.getCreatedAt());
        }
    }

    public record RecruiterDto(Long id, Long userId, String fullName, String email, String phone, String designation,
                               Long companyId, String companyName, AccountStatus accountStatus, LocalDateTime createdAt) {
        public static RecruiterDto from(RecruiterProfile r) {
            return new RecruiterDto(r.getId(), r.getUser().getId(), r.getUser().getFullName(), r.getUser().getEmail(),
                    r.getUser().getPhone(), r.getDesignation(), r.getCompany() == null ? null : r.getCompany().getId(),
                    r.getCompany() == null ? null : r.getCompany().getName(), r.getUser().getStatus(), r.getCreatedAt());
        }
    }

    public record JobHistoryItem(Long jobId, String title, JobStatus status, long applications, long placements, LocalDateTime createdAt) {
    }

    public record CompanyStatsDto(Long companyId, String companyName, long totalJobs, long openJobs, long totalApplications,
                                  long shortlisted, long selected, long placements, BigDecimal averagePackage,
                                  BigDecimal highestPackage, long recruiters, List<JobHistoryItem> history) {
    }
}
