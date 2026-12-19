package com.jobquench.repository;

import com.jobquench.entity.*;
import com.jobquench.entity.enums.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InterviewRepository extends JpaRepository<Interview, Long>, JpaSpecificationExecutor<Interview> {
    List<Interview> findByStudentIdAndInterviewDateAndStatusIn(Long studentId, LocalDate date, Collection<InterviewStatus> statuses);
    List<Interview> findByCompanyIdAndInterviewerIgnoreCaseAndInterviewDateAndStatusIn(Long companyId, String interviewer, LocalDate date, Collection<InterviewStatus> statuses);
    List<Interview> findByInterviewDateBetweenAndStatusInAndReminderSentFalse(LocalDate from, LocalDate to, Collection<InterviewStatus> statuses);
    List<Interview> findByApplicationId(Long applicationId);
    List<Interview> findByApplicationIdAndStatusIn(Long applicationId, Collection<InterviewStatus> statuses);
    long countByInterviewDateGreaterThanEqualAndStatusIn(LocalDate date, Collection<InterviewStatus> statuses);
    long countByCompanyIdAndInterviewDateGreaterThanEqualAndStatusIn(Long companyId, LocalDate date, Collection<InterviewStatus> statuses);
}
