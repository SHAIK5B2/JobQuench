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

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long>, JpaSpecificationExecutor<JobApplication> {
    Optional<JobApplication> findByJobIdAndStudentId(Long jobId, Long studentId);
    boolean existsByJobIdAndStudentId(Long jobId, Long studentId);
    Page<JobApplication> findByStudentId(Long studentId, Pageable pageable);
    List<JobApplication> findByStudentId(Long studentId);
    List<JobApplication> findByJobId(Long jobId);
    long countByJobId(Long jobId);
    long countByStatus(ApplicationStatus status);
    long countByStudentId(Long studentId);
    long countByStudentIdAndStatus(Long studentId, ApplicationStatus status);
    long countByJobCompanyId(Long companyId);
    long countByJobCompanyIdAndStatus(Long companyId, ApplicationStatus status);
    long countByJobCompanyIdAndStatusIn(Long companyId, Collection<ApplicationStatus> statuses);
    long countByStatusIn(Collection<ApplicationStatus> statuses);
    boolean existsByStudentIdAndJobCompanyId(Long studentId, Long companyId);
    @Query("select count(distinct a.student.id) from JobApplication a where a.status in :statuses")
    long countDistinctStudentsByStatusIn(@Param("statuses") Collection<ApplicationStatus> statuses);
    @Query("select a.student.id from JobApplication a where a.status in :statuses")
    List<Long> findStudentIdsByStatusIn(@Param("statuses") Collection<ApplicationStatus> statuses);
}
