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

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByStudentIdOrderByCreatedAtDesc(Long studentId);
    Optional<Resume> findFirstByStudentIdAndActiveTrueOrderByCreatedAtDesc(Long studentId);
    List<Resume> findByStudentIdAndActiveTrue(Long studentId);
    boolean existsByStudentIdAndActiveTrue(Long studentId);
}
