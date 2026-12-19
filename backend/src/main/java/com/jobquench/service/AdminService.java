package com.jobquench.service;

import com.jobquench.dto.AdminDtos.*;
import com.jobquench.dto.CommonDtos.AcademicYearDto;
import com.jobquench.dto.CommonDtos.DepartmentDto;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.CompanyStatus;
import com.jobquench.entity.enums.JobStatus;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import com.jobquench.security.SecurityUtils;
import com.jobquench.security.TokenBlacklistService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final DepartmentRepository departments;
    private final AcademicYearRepository academicYears;
    private final AuditLogRepository auditLogs;
    private final StudentProfileRepository students;
    private final CompanyRepository companies;
    private final JobRepository jobs;
    private final JobApplicationRepository applications;
    private final PlacementRecordRepository placements;
    private final PlacementDriveRepository drives;
    private final InterviewRepository interviews;
    private final CourseRepository courses;
    private final CompanyReviewRepository reviews;
    private final PasswordEncoder passwordEncoder;
    private final SettingsService settings;
    private final AuditService audit;

    // ------------------------------------------------------------------ users
    @Transactional(readOnly = true)
    public PageResponse<AdminUserDto> listUsers(String q, RoleName role, AccountStatus status, Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("email")), like), cb.like(cb.lower(root.get("fullName")), like)));
            }
            if (status != null) ps.add(cb.equal(root.get("status"), status));
            if (role != null) {
                query.distinct(true);
                ps.add(cb.equal(root.join("roles").get("name"), role));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(users.findAll(spec, pageable), AdminUserDto::from);
    }

    @Transactional(readOnly = true)
    public AdminUserDto getUser(Long id) { return AdminUserDto.from(findUser(id)); }

    /** Administrators create placement officers and other administrators; students/recruiters/alumni register themselves. */
    @Transactional
    public AdminUserDto createUser(CreateUserRequest req) {
        if (req.role() != RoleName.PLACEMENT_OFFICER && req.role() != RoleName.ADMIN) {
            throw new BadRequestException("Only placement officer and admin accounts are created here; other roles register themselves");
        }
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw new ConflictException("An account with this email already exists");
        User u = new User();
        u.setEmail(email);
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setStatus(AccountStatus.ACTIVE);
        u.getRoles().add(roles.findByName(req.role()).orElseThrow(() -> new IllegalStateException("Role missing: " + req.role())));
        u = users.save(u);
        audit.log("USER_CREATED", "User", u.getId(), email + " as " + req.role());
        return AdminUserDto.from(u);
    }

    @Transactional
    public AdminUserDto updateUser(Long id, UpdateUserRequest req) {
        User u = findUser(id);
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        users.save(u);
        audit.log("USER_UPDATED", "User", id, u.getEmail());
        return AdminUserDto.from(u);
    }

    @Transactional
    public AdminUserDto setStatus(Long id, AccountStatus status) {
        User u = findUser(id);
        if (u.getId().equals(SecurityUtils.currentUserId()) && status != AccountStatus.ACTIVE) throw new BadRequestException("You cannot deactivate your own account");
        if (u.hasRole(RoleName.ADMIN) && status != AccountStatus.ACTIVE) requireAnotherActiveAdmin(u);
        u.setStatus(status);
        users.save(u);
        audit.log("USER_STATUS_CHANGED", "User", id, u.getEmail() + " -> " + status);
        return AdminUserDto.from(u);
    }

    @Transactional
    public AdminUserDto setRoles(Long id, Set<RoleName> names) {
        User u = findUser(id);
        boolean wasAdmin = u.hasRole(RoleName.ADMIN);
        if (wasAdmin && !names.contains(RoleName.ADMIN)) {
            if (u.getId().equals(SecurityUtils.currentUserId())) throw new BadRequestException("You cannot remove your own administrator role");
            requireAnotherActiveAdmin(u);
        }
        if (names.contains(RoleName.STUDENT) && !u.hasRole(RoleName.STUDENT)
                || names.contains(RoleName.RECRUITER) && !u.hasRole(RoleName.RECRUITER)
                || names.contains(RoleName.ALUMNI) && !u.hasRole(RoleName.ALUMNI)) {
            throw new BadRequestException("Student, recruiter and alumni roles come with a profile created at registration and cannot be granted here");
        }
        Set<Role> newRoles = new HashSet<>();
        for (RoleName n : names) newRoles.add(roles.findByName(n).orElseThrow(() -> new BadRequestException("Unknown role " + n)));
        u.getRoles().clear();
        u.getRoles().addAll(newRoles);
        users.save(u);
        audit.log("USER_ROLES_CHANGED", "User", id, u.getEmail() + " -> " + names);
        return AdminUserDto.from(u);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User u = findUser(id);
        u.setPasswordHash(passwordEncoder.encode(newPassword));
        u.setResetToken(null);
        u.setResetTokenExpiry(null);
        users.save(u);
        audit.log("USER_PASSWORD_RESET", "User", id, u.getEmail());
    }

    /** Users own history (applications, audit entries...), so "delete" deactivates the account instead of removing rows. */
    @Transactional
    public AdminUserDto deactivate(Long id) { return setStatus(id, AccountStatus.INACTIVE); }

    private void requireAnotherActiveAdmin(User target) {
        long others = users.findByRoles_Name(RoleName.ADMIN).stream()
                .filter(a -> !a.getId().equals(target.getId()) && a.getStatus() == AccountStatus.ACTIVE).count();
        if (others == 0) throw new ConflictException("At least one active administrator must remain");
    }

    private User findUser(Long id) { return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found")); }

    // ------------------------------------------------------------------ departments
    @Transactional(readOnly = true)
    public List<DepartmentDto> listDepartments() { return departments.findAllByOrderByNameAsc().stream().map(DepartmentDto::from).toList(); }

    @Transactional
    public DepartmentDto createDepartment(DepartmentRequest req) {
        String code = req.code().trim().toUpperCase();
        if (departments.existsByCodeIgnoreCase(code)) throw new ConflictException("Department code already exists");
        Department d = new Department();
        d.setCode(code);
        d.setName(req.name().trim());
        d.setActive(req.active() == null || req.active());
        d = departments.save(d);
        audit.log("DEPARTMENT_CREATED", "Department", d.getId(), code);
        return DepartmentDto.from(d);
    }

    @Transactional
    public DepartmentDto updateDepartment(Long id, DepartmentRequest req) {
        Department d = departments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        String code = req.code().trim().toUpperCase();
        departments.findByCodeIgnoreCase(code).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflictException("Department code already exists"); });
        d.setCode(code);
        d.setName(req.name().trim());
        if (req.active() != null) d.setActive(req.active());
        departments.save(d);
        audit.log("DEPARTMENT_UPDATED", "Department", id, code);
        return DepartmentDto.from(d);
    }

    @Transactional
    public void deleteDepartment(Long id) {
        Department d = departments.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department not found"));
        boolean used = students.findAll().stream().anyMatch(s -> s.getDepartment() != null && s.getDepartment().getId().equals(id));
        if (used) {
            d.setActive(false);
            departments.save(d);
            audit.log("DEPARTMENT_DEACTIVATED", "Department", id, d.getCode());
        } else {
            try {
                departments.delete(d);
                departments.flush();
            } catch (org.springframework.dao.DataIntegrityViolationException e) {
                throw new ConflictException("Department is referenced by other records; deactivate it instead");
            }
            audit.log("DEPARTMENT_DELETED", "Department", id, d.getCode());
        }
    }

    // ------------------------------------------------------------------ academic years
    @Transactional(readOnly = true)
    public List<AcademicYearDto> listAcademicYears() { return academicYears.findAllByOrderByStartYearDesc().stream().map(AcademicYearDto::from).toList(); }

    @Transactional
    public AcademicYearDto createAcademicYear(AcademicYearRequest req) {
        if (req.endYear() < req.startYear()) throw new BadRequestException("End year cannot be before start year");
        String label = req.label().trim();
        if (academicYears.findByLabelIgnoreCase(label).isPresent()) throw new ConflictException("Academic year label already exists");
        AcademicYear a = new AcademicYear();
        apply(a, req, label);
        return AcademicYearDto.from(a);
    }

    @Transactional
    public AcademicYearDto updateAcademicYear(Long id, AcademicYearRequest req) {
        if (req.endYear() < req.startYear()) throw new BadRequestException("End year cannot be before start year");
        AcademicYear a = academicYears.findById(id).orElseThrow(() -> new ResourceNotFoundException("Academic year not found"));
        String label = req.label().trim();
        academicYears.findByLabelIgnoreCase(label).filter(x -> !x.getId().equals(id)).ifPresent(x -> { throw new ConflictException("Academic year label already exists"); });
        apply(a, req, label);
        return AcademicYearDto.from(a);
    }

    private void apply(AcademicYear a, AcademicYearRequest req, String label) {
        if (req.current()) {
            List<AcademicYear> others = academicYears.findByCurrentTrue();
            others.forEach(o -> o.setCurrent(false));
            academicYears.saveAll(others);
        }
        a.setLabel(label);
        a.setStartYear(req.startYear());
        a.setEndYear(req.endYear());
        a.setCurrent(req.current());
        academicYears.save(a);
        audit.log("ACADEMIC_YEAR_SAVED", "AcademicYear", a.getId(), label);
    }

    @Transactional
    public void deleteAcademicYear(Long id) {
        AcademicYear a = academicYears.findById(id).orElseThrow(() -> new ResourceNotFoundException("Academic year not found"));
        try {
            academicYears.delete(a);
            academicYears.flush();
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new ConflictException("Academic year is referenced by other records and cannot be deleted");
        }
        audit.log("ACADEMIC_YEAR_DELETED", "AcademicYear", id, a.getLabel());
    }

    // ------------------------------------------------------------------ settings, audit, stats
    public Map<String, String> getSettings() { return settings.all(); }

    @Transactional
    public Map<String, String> updateSettings(Map<String, String> values) {
        Map<String, String> result = settings.update(values);
        audit.log("SETTINGS_UPDATED", "SystemSetting", null, String.join(",", values.keySet()));
        return result;
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogDto> auditLogs(String action, String user, String entityType, LocalDate from, LocalDate to, Pageable pageable) {
        Specification<AuditLog> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (action != null && !action.isBlank()) ps.add(cb.like(cb.lower(root.get("action")), "%" + action.trim().toLowerCase() + "%"));
            if (user != null && !user.isBlank()) ps.add(cb.like(cb.lower(root.get("userEmail")), "%" + user.trim().toLowerCase() + "%"));
            if (entityType != null && !entityType.isBlank()) ps.add(cb.equal(cb.lower(root.get("entityType")), entityType.trim().toLowerCase()));
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from.atStartOfDay()));
            if (to != null) ps.add(cb.lessThan(root.get("createdAt"), to.plusDays(1).atStartOfDay()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(auditLogs.findAll(spec, pageable), AuditLogDto::from);
    }

    @Transactional(readOnly = true)
    public SystemStats stats() {
        Map<String, Long> byRole = new LinkedHashMap<>();
        for (RoleName r : RoleName.values()) byRole.put(r.name(), users.countByRoles_Name(r));
        return new SystemStats(users.count(), users.countByStatus(AccountStatus.ACTIVE), byRole, students.count(), companies.count(),
                companies.countByStatus(CompanyStatus.PENDING), jobs.count(), jobs.countByStatus(JobStatus.OPEN), applications.count(),
                placements.count(), drives.count(), interviews.count(), courses.countByActiveTrue(), reviews.countByFlaggedTrue(), auditLogs.count());
    }
}
