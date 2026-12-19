package com.jobquench.service;

import com.jobquench.entity.*;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.UnauthorizedException;
import com.jobquench.repository.*;
import com.jobquench.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Resolves the current user's profiles and centralises ownership / tenant checks. */
@Service
@RequiredArgsConstructor
public class AccessService {
    private final UserRepository users;
    private final StudentProfileRepository students;
    private final RecruiterProfileRepository recruiters;
    private final AlumniProfileRepository alumni;
    private final JobApplicationRepository applications;

    public User currentUser() {
        return users.findById(SecurityUtils.currentUserId()).orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    public StudentProfile currentStudent() {
        return students.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> new ForbiddenException("Student profile not found for this account"));
    }

    public RecruiterProfile currentRecruiter() {
        return recruiters.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> new ForbiddenException("Recruiter profile not found for this account"));
    }

    public Company currentCompany() {
        Company c = currentRecruiter().getCompany();
        if (c == null) throw new ConflictException("Create or join a company profile first");
        return c;
    }

    public AlumniProfile currentAlumni() {
        return alumni.findByUserId(SecurityUtils.currentUserId())
                .orElseThrow(() -> new ForbiddenException("Alumni profile not found for this account"));
    }

    public boolean isStaff() { return SecurityUtils.isStaff(); }

    public boolean isRecruiter() { return SecurityUtils.hasRole(RoleName.RECRUITER); }

    public boolean isStudent() { return SecurityUtils.hasRole(RoleName.STUDENT); }

    /** Id of the recruiter's company, or null when the current user is not a recruiter / has no company. */
    public Long recruiterCompanyIdOrNull() {
        if (!isRecruiter()) return null;
        return recruiters.findByUserId(SecurityUtils.currentUserId()).map(RecruiterProfile::getCompany).map(Company::getId).orElse(null);
    }

    public boolean isSelf(StudentProfile p) { return p.getUser().getId().equals(SecurityUtils.currentUserId()); }

    /** Students: self only. Staff: all. Recruiters: only students that applied to their company. */
    public void requireCanViewStudent(StudentProfile p) {
        if (isSelf(p) || isStaff()) return;
        Long companyId = recruiterCompanyIdOrNull();
        if (companyId != null && applications.existsByStudentIdAndJobCompanyId(p.getId(), companyId)) return;
        throw new ForbiddenException("You are not authorised to view this student's profile");
    }

    public void requireCanEditStudent(StudentProfile p) {
        if (isSelf(p) || isStaff()) return;
        throw new ForbiddenException("You can only modify your own profile");
    }

    public boolean canManageCompany(Company c) {
        if (isStaff()) return true;
        Long id = recruiterCompanyIdOrNull();
        return id != null && id.equals(c.getId());
    }

    public void requireCompanyAccess(Company c) {
        if (!canManageCompany(c)) throw new ForbiddenException("You can only access your own company's data");
    }
}
