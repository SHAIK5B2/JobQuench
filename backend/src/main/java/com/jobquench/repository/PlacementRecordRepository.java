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

public interface PlacementRecordRepository extends JpaRepository<PlacementRecord, Long>, JpaSpecificationExecutor<PlacementRecord> {
    List<PlacementRecord> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    boolean existsByStudentIdAndCompanyIdAndJobRoleIgnoreCase(Long studentId, Long companyId, String jobRole);
    Optional<PlacementRecord> findByApplicationId(Long applicationId);
    boolean existsByStudentIdAndStatusIn(Long studentId, Collection<PlacementStatus> statuses);
    long countByStatusIn(Collection<PlacementStatus> statuses);
    long countByCompanyId(Long companyId);
    long countByCompanyIdAndStatusIn(Long companyId, Collection<PlacementStatus> statuses);
    @Query("select distinct p.student.id from PlacementRecord p where p.status in :statuses")
    List<Long> findStudentIdsByStatusIn(@Param("statuses") Collection<PlacementStatus> statuses);
}
