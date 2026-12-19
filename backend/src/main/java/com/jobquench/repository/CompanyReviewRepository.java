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

public interface CompanyReviewRepository extends JpaRepository<CompanyReview, Long>, JpaSpecificationExecutor<CompanyReview> {
    @Query("select avg(r.rating) from CompanyReview r where r.company.id = :companyId and r.hidden = false")
    Double averageRating(@Param("companyId") Long companyId);
    long countByCompanyIdAndHiddenFalse(Long companyId);
    long countByFlaggedTrue();
}
