package com.jobquench.dto;

import com.jobquench.entity.Job;
import com.jobquench.entity.enums.ApplicationStatus;
import com.jobquench.entity.enums.EmploymentType;
import com.jobquench.entity.enums.JobStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class JobDtos {
    private JobDtos() { }

    public record JobRequest(
            @NotBlank(message = "Title is required") @Size(max = 150, message = "Title can be at most 150 characters") String title,
            @NotBlank @Size(min = 20, max = 8000, message = "Description must be between 20 and 8000 characters") String description,
            @Size(max = 8000, message = "Responsibilities can be at most 8000 characters") String responsibilities,
            @Size(max = 255, message = "Qualification can be at most 255 characters") String requiredQualification,
            @DecimalMin(value = "0.0", message = "Minimum CGPA must be between 0 and 10") @DecimalMax(value = "10.0", message = "Minimum CGPA must be between 0 and 10") BigDecimal minCgpa,
            @Min(value = 0, message = "Maximum backlogs must be between 0 and 50") @Max(value = 50, message = "Maximum backlogs must be between 0 and 50") Integer maxBacklogs,
            @Min(value = 2000, message = "Graduation year must be a 4-digit year between 2000 and 2100") @Max(value = 2100, message = "Graduation year must be a 4-digit year between 2000 and 2100") Integer graduationYear,
            @Size(max = 150, message = "Location can be at most 150 characters") String location,
            @NotNull EmploymentType employmentType,
            @DecimalMin(value = "0.0", message = "Package cannot be negative") @DecimalMax(value = "1000.0", message = "Package is entered in LPA (lakhs per annum), for example 6.5. The maximum is 1000 LPA") BigDecimal salaryPackage,
            @NotNull(message = "Application deadline is required") @Future(message = "Application deadline must be in the future") LocalDateTime applicationDeadline,
            @NotNull(message = "Vacancies is required") @Min(value = 1, message = "Vacancies must be between 1 and 10000") @Max(value = 10000, message = "Vacancies must be between 1 and 10000") Integer vacancies,
            @Size(max = 4000, message = "Interview process can be at most 4000 characters") String interviewProcess,
            List<@NotBlank @Size(max = 80) String> requiredSkills,
            List<Long> eligibleDepartmentIds,
            Long companyId,
            boolean submit) {
    }

    public record ReviewRequest(@Size(max = 500) String remarks, Boolean publishNow) {
    }

    public record DepartmentLite(Long id, String code, String name) {
    }

    public record MatchSummary(boolean eligible, int matchPercentage, List<String> missingSkills, List<String> reasons) {
    }

    public record JobDto(Long id, Long companyId, String companyName, String companyLogoUrl, String title, String description,
                         String responsibilities, String requiredQualification, BigDecimal minCgpa, Integer maxBacklogs,
                         Integer graduationYear, String location, EmploymentType employmentType, BigDecimal salaryPackage,
                         LocalDateTime applicationDeadline, Integer vacancies, String interviewProcess, JobStatus status,
                         String reviewRemarks, List<String> requiredSkills, List<DepartmentLite> eligibleDepartments,
                         long applicationCount, Long postedById, String postedByName, LocalDateTime createdAt,
                         MatchSummary match, boolean applied, ApplicationStatus applicationStatus, Long applicationId) {
        public static JobDto from(Job j, long applicationCount, MatchSummary match, ApplicationStatus appStatus, Long appId) {
            return new JobDto(j.getId(), j.getCompany().getId(), j.getCompany().getName(),
                    j.getCompany().getLogoPath() == null ? null : "/api/companies/" + j.getCompany().getId() + "/logo",
                    j.getTitle(), j.getDescription(), j.getResponsibilities(), j.getRequiredQualification(), j.getMinCgpa(),
                    j.getMaxBacklogs(), j.getGraduationYear(), j.getLocation(), j.getEmploymentType(), j.getSalaryPackage(),
                    j.getApplicationDeadline(), j.getVacancies(), j.getInterviewProcess(), j.getStatus(), j.getReviewRemarks(),
                    j.getRequiredSkills().stream().map(s -> s.getName()).sorted(String.CASE_INSENSITIVE_ORDER).toList(),
                    j.getEligibleDepartments().stream().map(d -> new DepartmentLite(d.getId(), d.getCode(), d.getName()))
                            .sorted(java.util.Comparator.comparing(DepartmentLite::code)).toList(),
                    applicationCount, j.getPostedBy().getId(), j.getPostedBy().getFullName(), j.getCreatedAt(), match,
                    appStatus != null, appStatus, appId);
        }
    }
}
