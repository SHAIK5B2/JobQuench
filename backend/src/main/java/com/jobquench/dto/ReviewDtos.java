package com.jobquench.dto;

import com.jobquench.entity.CompanyReview;
import com.jobquench.entity.InterviewExperience;
import com.jobquench.entity.enums.InterviewDifficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public final class ReviewDtos {
    private ReviewDtos() { }

    public record InterviewExperienceInput(@NotNull InterviewDifficulty difficulty, @Size(max = 4000) String technicalQuestions,
                                           @Size(max = 4000) String hrExperience, @Size(max = 4000) String experienceText) {
    }

    public record ReviewRequest(@NotNull Long companyId, @Size(max = 120) String jobRole, @NotNull @Min(1) @Max(5) Integer rating,
                                @Size(max = 4000) String reviewText, @Valid InterviewExperienceInput interview) {
    }

    public record ModerateRequest(boolean hidden, @Size(max = 500) String note) {
    }

    public record InterviewExperienceDto(InterviewDifficulty difficulty, String technicalQuestions, String hrExperience, String experienceText) {
        public static InterviewExperienceDto from(InterviewExperience e) {
            return e == null ? null : new InterviewExperienceDto(e.getDifficulty(), e.getTechnicalQuestions(), e.getHrExperience(), e.getExperienceText());
        }
    }

    public record ReviewDto(Long id, Long companyId, String companyName, Long authorId, String authorName, String authorRole,
                            String jobRole, Integer rating, String reviewText, boolean hidden, boolean flagged, String moderationNote,
                            InterviewExperienceDto interview, boolean mine, LocalDateTime createdAt) {
        public static ReviewDto from(CompanyReview r, boolean mine) {
            return new ReviewDto(r.getId(), r.getCompany().getId(), r.getCompany().getName(), r.getAuthor().getId(), r.getAuthor().getFullName(),
                    r.getAuthor().primaryRole() == null ? null : r.getAuthor().primaryRole().name(), r.getJobRole(), r.getRating(),
                    r.getReviewText(), r.isHidden(), r.isFlagged(), r.getModerationNote(), InterviewExperienceDto.from(r.getInterviewExperience()),
                    mine, r.getCreatedAt());
        }
    }

    public record RatingSummary(Long companyId, String companyName, Double averageRating, long reviewCount) {
    }
}
