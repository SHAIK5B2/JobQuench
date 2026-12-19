package com.jobquench.dto;

import com.jobquench.entity.Feedback;
import com.jobquench.entity.enums.QuestionType;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.entity.enums.SurveyStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class SurveyDtos {
    private SurveyDtos() { }

    public record QuestionInput(@NotBlank @Size(max = 500) String text, @NotNull QuestionType type, Boolean required,
                                List<@NotBlank @Size(max = 255) String> options) {
    }

    public record SurveyRequest(@NotBlank @Size(max = 200) String title, @Size(max = 1000) String description, RoleName targetRole,
                                LocalDateTime deadline, @NotEmpty @Size(max = 40) List<@Valid QuestionInput> questions) {
    }

    public record OptionDto(Long id, String text) {
    }

    public record QuestionDto(Long id, String text, QuestionType type, boolean required, List<OptionDto> options) {
    }

    public record SurveyDto(Long id, String title, String description, RoleName targetRole, LocalDateTime deadline, SurveyStatus status,
                            String createdByName, int questionCount, long responseCount, boolean responded, List<QuestionDto> questions,
                            LocalDateTime createdAt) {
    }

    public record AnswerInput(@NotNull Long questionId, Long optionId, @Size(max = 2000) String text, @Min(1) @Max(5) Integer rating) {
    }

    public record SubmitRequest(@NotNull List<@Valid AnswerInput> answers) {
    }

    public record QuestionResult(Long questionId, String text, QuestionType type, long answered, Map<String, Long> optionCounts,
                                 Double averageRating, List<String> textAnswers) {
    }

    public record SurveyResults(Long surveyId, String title, SurveyStatus status, long totalResponses, List<QuestionResult> questions) {
    }

    public record FeedbackRequest(@NotBlank @Size(max = 60) String category, @NotBlank @Size(max = 200) String subject,
                                  @NotBlank @Size(max = 2000) String message, @Min(1) @Max(5) Integer rating) {
    }

    public record FeedbackDto(Long id, Long userId, String userName, String userEmail, String category, String subject, String message,
                              Integer rating, LocalDateTime createdAt) {
        public static FeedbackDto from(Feedback f) {
            return new FeedbackDto(f.getId(), f.getUser().getId(), f.getUser().getFullName(), f.getUser().getEmail(), f.getCategory(),
                    f.getSubject(), f.getMessage(), f.getRating(), f.getCreatedAt());
        }
    }
}
