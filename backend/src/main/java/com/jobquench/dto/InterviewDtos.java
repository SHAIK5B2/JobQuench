package com.jobquench.dto;

import com.jobquench.entity.Interview;
import com.jobquench.entity.enums.InterviewResult;
import com.jobquench.entity.enums.InterviewStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class InterviewDtos {
    private InterviewDtos() { }

    private static final String URL = "^(https?://\\S+)?$";

    public record InterviewRequest(@NotNull Long applicationId, @NotBlank @Size(max = 100) String roundName,
                                   @NotNull LocalDate interviewDate, @NotNull LocalTime startTime, @NotNull LocalTime endTime,
                                   @Size(max = 200) String location,
                                   @Pattern(regexp = URL, message = "Meeting link must be a valid http(s) URL") @Size(max = 255) String meetingLink,
                                   @Size(max = 120) String interviewer) {
    }

    public record InterviewUpdateRequest(@NotBlank @Size(max = 100) String roundName, @NotNull LocalDate interviewDate,
                                         @NotNull LocalTime startTime, @NotNull LocalTime endTime,
                                         @Size(max = 200) String location,
                                         @Pattern(regexp = URL, message = "Meeting link must be a valid http(s) URL") @Size(max = 255) String meetingLink,
                                         @Size(max = 120) String interviewer) {
    }

    public record CancelRequest(@Size(max = 500) String reason) {
    }

    public record ResultRequest(@NotNull InterviewResult result, @Size(max = 1000) String feedback) {
    }

    public record InterviewDto(Long id, Long applicationId, Long studentId, String studentName, String studentEmail, Long companyId,
                               String companyName, Long jobId, String jobTitle, String roundName, LocalDate interviewDate,
                               LocalTime startTime, LocalTime endTime, String location, String meetingLink, String interviewer,
                               InterviewStatus status, InterviewResult result, String feedback, LocalDateTime createdAt) {
        public static InterviewDto from(Interview i) {
            return new InterviewDto(i.getId(), i.getApplication() == null ? null : i.getApplication().getId(), i.getStudent().getId(),
                    i.getStudent().getUser().getFullName(), i.getStudent().getUser().getEmail(), i.getCompany().getId(),
                    i.getCompany().getName(), i.getJob() == null ? null : i.getJob().getId(), i.getJob() == null ? null : i.getJob().getTitle(),
                    i.getRoundName(), i.getInterviewDate(), i.getStartTime(), i.getEndTime(), i.getLocation(), i.getMeetingLink(),
                    i.getInterviewer(), i.getStatus(), i.getResult(), i.getFeedback(), i.getCreatedAt());
        }
    }
}
