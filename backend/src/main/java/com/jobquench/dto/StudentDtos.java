package com.jobquench.dto;

import com.jobquench.entity.*;
import com.jobquench.entity.enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class StudentDtos {
    private StudentDtos() { }

    public static final String URL_RULE = "^(https?://\\S+)?$";
    public static final String URL_MSG = "Must be a valid http(s) URL";

    public record SkillInput(@NotBlank @Size(max = 80) String name, SkillCategory category,
                             @Min(1) @Max(5) Integer proficiency) {
    }

    public record ProjectInput(@NotBlank @Size(max = 150) String title, @Size(max = 4000) String description,
                               @Size(max = 255) String techStack,
                               @Pattern(regexp = URL_RULE, message = URL_MSG) @Size(max = 255) String projectUrl) {
    }

    public record CertificationInput(@NotBlank @Size(max = 150) String name, @Size(max = 150) String issuer,
                                     @PastOrPresent LocalDate issueDate,
                                     @Pattern(regexp = URL_RULE, message = URL_MSG) @Size(max = 255) String credentialUrl,
                                     Long documentId) {
    }

    public record ExperienceInput(@NotNull ExperienceType type, @NotBlank @Size(max = 150) String organization,
                                  @NotBlank @Size(max = 120) String jobRole, LocalDate startDate, LocalDate endDate,
                                  @Size(max = 4000) String description) {
    }

    public record StudentProfileRequest(
            @NotBlank @Size(max = 120) String fullName,
            @Pattern(regexp = "^([0-9+\\-\\s()]{7,20})?$", message = "Invalid phone number") String phone,
            @NotBlank @Size(max = 40) String registrationNumber,
            @NotNull Long departmentId,
            Long academicYearId,
            @NotBlank @Size(max = 80) String degree,
            @NotNull @Min(2000) @Max(2100) Integer graduationYear,
            @NotNull @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal cgpa,
            @NotNull @Min(0) @Max(50) Integer backlogCount,
            @Pattern(regexp = URL_RULE, message = URL_MSG) @Size(max = 255) String linkedinUrl,
            @Pattern(regexp = URL_RULE, message = URL_MSG) @Size(max = 255) String githubUrl,
            @Pattern(regexp = URL_RULE, message = URL_MSG) @Size(max = 255) String portfolioUrl,
            @Size(max = 120) String preferredLocation,
            EmploymentType preferredEmploymentType,
            @Valid List<SkillInput> skills,
            @Valid List<ProjectInput> projects,
            @Valid List<CertificationInput> certifications,
            @Valid List<ExperienceInput> experiences) {
    }

    public record EligibilityUpdateRequest(boolean eligible, @Size(max = 500) String remarks) {
    }

    public record StudentSkillDto(Long id, String name, SkillCategory category, Integer proficiency) {
        public static StudentSkillDto from(StudentSkill s) {
            return new StudentSkillDto(s.getSkill().getId(), s.getSkill().getName(), s.getSkill().getCategory(), s.getProficiency());
        }
    }

    public record ProjectDto(Long id, String title, String description, String techStack, String projectUrl) {
        public static ProjectDto from(StudentProject p) {
            return new ProjectDto(p.getId(), p.getTitle(), p.getDescription(), p.getTechStack(), p.getProjectUrl());
        }
    }

    public record CertificationDto(Long id, String name, String issuer, LocalDate issueDate, String credentialUrl, Long documentId) {
        public static CertificationDto from(StudentCertification c) {
            return new CertificationDto(c.getId(), c.getName(), c.getIssuer(), c.getIssueDate(), c.getCredentialUrl(),
                    c.getDocument() == null ? null : c.getDocument().getId());
        }
    }

    public record ExperienceDto(Long id, ExperienceType type, String organization, String jobRole, LocalDate startDate,
                                LocalDate endDate, String description) {
        public static ExperienceDto from(StudentExperience e) {
            return new ExperienceDto(e.getId(), e.getType(), e.getOrganization(), e.getJobRole(), e.getStartDate(), e.getEndDate(), e.getDescription());
        }
    }

    /** {@code fileAvailable} is false when the PDF is listed in the database but cannot be found on the server's disk. */
    public record ResumeDto(Long id, String originalName, long sizeBytes, LocalDateTime uploadedAt, boolean active, boolean fileAvailable) {
        public static ResumeDto from(Resume r, boolean fileAvailable) {
            return new ResumeDto(r.getId(), r.getOriginalName(), r.getSizeBytes(), r.getCreatedAt(), r.isActive(), fileAvailable);
        }
    }

    public record StudentProfileDto(Long id, Long userId, String fullName, String email, String phone, String registrationNumber,
                                    Long departmentId, String departmentName, String degree, Long academicYearId,
                                    String academicYearLabel, Integer graduationYear, BigDecimal cgpa, Integer backlogCount,
                                    String linkedinUrl, String githubUrl, String portfolioUrl, String preferredLocation,
                                    EmploymentType preferredEmploymentType, Integer profileCompletion, boolean placementEligible,
                                    String eligibilityRemarks, boolean placed, AccountStatus accountStatus, ResumeDto resume,
                                    List<StudentSkillDto> skills, List<ProjectDto> projects, List<CertificationDto> certifications,
                                    List<ExperienceDto> experiences) {
    }

    public record StudentSummaryDto(Long id, Long userId, String fullName, String email, String phone, String registrationNumber,
                                    Long departmentId, String departmentName, Integer graduationYear, BigDecimal cgpa,
                                    Integer backlogCount, Integer profileCompletion, boolean placementEligible, boolean placed,
                                    AccountStatus accountStatus) {
    }
}
