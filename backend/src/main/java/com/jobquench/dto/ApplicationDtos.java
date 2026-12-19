package com.jobquench.dto;

import com.jobquench.dto.DocumentDtos.DocumentDto;
import com.jobquench.dto.InterviewDtos.InterviewDto;
import com.jobquench.dto.StudentDtos.StudentProfileDto;
import com.jobquench.entity.ApplicationStatusHistory;
import com.jobquench.entity.JobApplication;
import com.jobquench.entity.enums.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ApplicationDtos {
    private ApplicationDtos() { }

    public record ApplyRequest(@NotNull Long jobId, Long resumeId, List<Long> documentIds, @Size(max = 1000) String coverNote) {
    }

    public record StatusUpdateRequest(@NotNull ApplicationStatus status, @Size(max = 500) String remarks) {
    }

    public record NotifyApplicantsRequest(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 1000) String message,
                                          ApplicationStatus status) {
    }

    public record HistoryDto(Long id, ApplicationStatus fromStatus, ApplicationStatus toStatus, String changedBy, String remarks,
                             LocalDateTime changedAt) {
        public static HistoryDto from(ApplicationStatusHistory h) {
            return new HistoryDto(h.getId(), h.getFromStatus(), h.getToStatus(), h.getChangedBy() == null ? "System" : h.getChangedBy().getFullName(),
                    h.getRemarks(), h.getCreatedAt());
        }
    }

    public record ApplicationDto(Long id, Long jobId, String jobTitle, Long companyId, String companyName, LocalDateTime applicationDeadline,
                                 Long studentId, String studentName, String studentEmail, String registrationNumber, String departmentName,
                                 BigDecimal cgpa, Integer backlogCount, Integer graduationYear, ApplicationStatus status,
                                 Integer matchPercentage, Long resumeId, String coverNote, LocalDateTime appliedAt,
                                 LocalDateTime updatedAt, boolean canWithdraw) {
        public static ApplicationDto from(JobApplication a, boolean canWithdraw) {
            var s = a.getStudent();
            var j = a.getJob();
            return new ApplicationDto(a.getId(), j.getId(), j.getTitle(), j.getCompany().getId(), j.getCompany().getName(),
                    j.getApplicationDeadline(), s.getId(), s.getUser().getFullName(), s.getUser().getEmail(), s.getRegistrationNumber(),
                    s.getDepartment() == null ? null : s.getDepartment().getName(), s.getCgpa(), s.getBacklogCount(), s.getGraduationYear(),
                    a.getStatus(), a.getMatchPercentage(), a.getResume() == null ? null : a.getResume().getId(), a.getCoverNote(),
                    a.getAppliedAt(), a.getUpdatedAt(), canWithdraw);
        }
    }

    public record ApplicationDetailDto(ApplicationDto application, StudentProfileDto student, List<HistoryDto> history,
                                       List<DocumentDto> documents, List<InterviewDto> interviews, EligibilityResult eligibility) {
    }
}
