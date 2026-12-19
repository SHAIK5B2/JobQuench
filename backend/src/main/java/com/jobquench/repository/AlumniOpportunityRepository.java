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

public interface AlumniOpportunityRepository extends JpaRepository<AlumniOpportunity, Long> {
    List<AlumniOpportunity> findAllByOrderByCreatedAtDesc();
    List<AlumniOpportunity> findByAlumniIdOrderByCreatedAtDesc(Long alumniId);
}
