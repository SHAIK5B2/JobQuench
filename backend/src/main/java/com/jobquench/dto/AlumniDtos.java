package com.jobquench.dto;

import com.jobquench.entity.AlumniOpportunity;
import com.jobquench.entity.AlumniProfile;
import com.jobquench.entity.MentorshipRequest;
import com.jobquench.entity.enums.MentorshipStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class AlumniDtos {
    private AlumniDtos() { }

    public record AlumniRequest(@NotBlank @Size(max = 120) String fullName,
                                @Min(1980) @Max(2100) Integer graduationYear, Long departmentId,
                                @Size(max = 150) String currentCompany, @Size(max = 120) String currentJobRole,
                                @Size(max = 100) String industry, @Min(0) @Max(60) Integer experienceYears,
                                @Size(max = 6000) String careerJourney, @Size(max = 6000) String interviewTips,
                                @Pattern(regexp = "^(https?://\\S+)?$", message = "Must be a valid http(s) URL") @Size(max = 255) String linkedinUrl,
                                Boolean openToMentorship, List<@NotBlank @Size(max = 80) String> skills) {
    }

    public record AlumniDto(Long id, Long userId, String fullName, Integer graduationYear, Long departmentId, String departmentName,
                            String currentCompany, String currentJobRole, String industry, Integer experienceYears,
                            String careerJourney, String interviewTips, String linkedinUrl, boolean openToMentorship,
                            List<String> skills) {
        public static AlumniDto from(AlumniProfile a) {
            return new AlumniDto(a.getId(), a.getUser().getId(), a.getUser().getFullName(), a.getGraduationYear(),
                    a.getDepartment() == null ? null : a.getDepartment().getId(), a.getDepartment() == null ? null : a.getDepartment().getName(),
                    a.getCurrentCompany(), a.getCurrentJobRole(), a.getIndustry(), a.getExperienceYears(), a.getCareerJourney(),
                    a.getInterviewTips(), a.getLinkedinUrl(), a.isOpenToMentorship(),
                    a.getSkills().stream().map(s -> s.getName()).sorted(String.CASE_INSENSITIVE_ORDER).toList());
        }
    }

    public record AlumniFilters(List<String> companies, List<String> industries, List<String> jobRoles) {
    }

    public record OpportunityRequest(@NotBlank @Size(max = 150) String title, @Size(max = 150) String company,
                                     @Size(max = 150) String location, @Size(max = 4000) String description,
                                     @Pattern(regexp = "^(https?://\\S+)?$", message = "Must be a valid http(s) URL") @Size(max = 255) String applyUrl) {
    }

    public record OpportunityDto(Long id, Long alumniId, String alumniName, String title, String company, String location,
                                 String description, String applyUrl, LocalDateTime createdAt) {
        public static OpportunityDto from(AlumniOpportunity o) {
            return new OpportunityDto(o.getId(), o.getAlumni().getId(), o.getAlumni().getUser().getFullName(), o.getTitle(), o.getCompany(),
                    o.getLocation(), o.getDescription(), o.getApplyUrl(), o.getCreatedAt());
        }
    }

    public record MentorshipCreateRequest(@NotNull Long alumniId, @NotBlank @Size(max = 1000) String message) {
    }

    public record MentorshipRespondRequest(boolean accept, @Size(max = 1000) String message) {
    }

    public record MentorshipDto(Long id, Long studentUserId, String studentName, Long alumniId, Long alumniUserId, String alumniName,
                                String alumniCompany, String message, MentorshipStatus status, String responseMessage,
                                LocalDateTime createdAt, LocalDateTime respondedAt) {
        public static MentorshipDto from(MentorshipRequest m) {
            return new MentorshipDto(m.getId(), m.getStudent().getId(), m.getStudent().getFullName(), m.getAlumni().getId(),
                    m.getAlumni().getUser().getId(), m.getAlumni().getUser().getFullName(), m.getAlumni().getCurrentCompany(),
                    m.getMessage(), m.getStatus(), m.getResponseMessage(), m.getCreatedAt(), m.getRespondedAt());
        }
    }
}
