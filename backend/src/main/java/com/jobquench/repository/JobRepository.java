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

public interface JobRepository extends JpaRepository<Job, Long>, JpaSpecificationExecutor<Job> {
    List<Job> findByStatusAndApplicationDeadlineBefore(JobStatus status, LocalDateTime deadline);
    List<Job> findByStatusAndApplicationDeadlineBetweenAndDeadlineNotifiedFalse(JobStatus status, LocalDateTime from, LocalDateTime to);
    long countByStatus(JobStatus status);
    long countByCompanyId(Long companyId);
    long countByCompanyIdAndStatus(Long companyId, JobStatus status);
    List<Job> findByCompanyIdOrderByCreatedAtDesc(Long companyId);
}
