package com.jobquench.service;

import com.jobquench.dto.DriveDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.DriveType;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DriveService {
    private final PlacementDriveRepository drives;
    private final DriveRegistrationRepository registrations;
    private final CompanyRepository companies;
    private final StudentProfileRepository students;
    private final RecruiterProfileRepository recruiters;
    private final AccessService access;
    private final NotificationService notifications;
    private final AuditService audit;

    @Transactional
    public DriveDto create(DriveRequest req) {
        validate(req, true);
        PlacementDrive d = new PlacementDrive();
        apply(d, req);
        d.setCreatedBy(access.currentUser());
        d = drives.save(d);
        notifyAudience(d);
        audit.log("DRIVE_CREATED", "PlacementDrive", d.getId(), d.getName());
        return toDto(d, null);
    }

    @Transactional
    public DriveDto update(Long id, DriveRequest req) {
        PlacementDrive d = find(id);
        validate(req, false);
        apply(d, req);
        drives.save(d);
        audit.log("DRIVE_UPDATED", "PlacementDrive", id, d.getName());
        return toDto(d, null);
    }

    @Transactional
    public void delete(Long id) {
        PlacementDrive d = find(id);
        registrations.deleteAll(registrations.findByDriveId(id));
        drives.delete(d);
        audit.log("DRIVE_DELETED", "PlacementDrive", id, d.getName());
    }

    @Transactional(readOnly = true)
    public PageResponse<DriveDto> list(LocalDate from, LocalDate to, DriveType type, String q, Boolean upcomingOnly, Pageable pageable) {
        StudentProfile sp = access.isStudent() ? access.currentStudent() : null;
        Specification<PlacementDrive> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.get("driveDate"), from));
            if (to != null) ps.add(cb.lessThanOrEqualTo(root.get("driveDate"), to));
            if (Boolean.TRUE.equals(upcomingOnly)) ps.add(cb.greaterThanOrEqualTo(root.get("driveDate"), LocalDate.now()));
            if (type != null) ps.add(cb.equal(root.get("driveType"), type));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("name")), like), cb.like(cb.lower(root.get("jobRole")), like),
                        cb.like(cb.lower(root.get("venue")), like)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(drives.findAll(spec, pageable), d -> toDto(d, sp));
    }

    @Transactional(readOnly = true)
    public DriveDto get(Long id) {
        return toDto(find(id), access.isStudent() ? access.currentStudent() : null);
    }

    @Transactional
    public DriveDto register(Long driveId) {
        StudentProfile sp = access.currentStudent();
        PlacementDrive d = find(driveId);
        if (!isOpen(d)) throw new ConflictException("Registration for this drive is closed");
        List<String> reasons = reasons(sp, d);
        if (!reasons.isEmpty()) throw new ForbiddenException("You are not eligible for this drive: " + String.join("; ", reasons));
        if (registrations.existsByDriveIdAndStudentId(driveId, sp.getId())) throw new ConflictException("You are already registered for this drive");
        DriveRegistration r = new DriveRegistration();
        r.setDrive(d);
        r.setStudent(sp);
        registrations.save(r);
        audit.log("DRIVE_REGISTERED", "PlacementDrive", driveId, sp.getUser().getEmail());
        return toDto(d, sp);
    }

    @Transactional
    public DriveDto unregister(Long driveId) {
        StudentProfile sp = access.currentStudent();
        PlacementDrive d = find(driveId);
        DriveRegistration r = registrations.findByDriveIdAndStudentId(driveId, sp.getId())
                .orElseThrow(() -> new ResourceNotFoundException("You are not registered for this drive"));
        if (!isOpen(d)) throw new ConflictException("Registration is closed, you can no longer cancel");
        registrations.delete(r);
        return toDto(d, sp);
    }

    @Transactional(readOnly = true)
    public List<RegistrationDto> registrationsOf(Long driveId) {
        PlacementDrive d = find(driveId);
        if (!access.isStaff()) {
            Long own = access.recruiterCompanyIdOrNull();
            if (own == null || d.getCompany() == null || !own.equals(d.getCompany().getId())) {
                throw new ForbiddenException("You can only see registrations for your own company's drives");
            }
        }
        return registrations.findByDriveId(driveId).stream().map(RegistrationDto::from).toList();
    }

    @Transactional
    public RegistrationDto markAttendance(Long driveId, Long studentId, boolean attended) {
        DriveRegistration r = registrations.findByDriveIdAndStudentId(driveId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
        r.setAttended(attended);
        registrations.save(r);
        return RegistrationDto.from(r);
    }

    @Transactional(readOnly = true)
    public List<DriveDto> myRegistered() {
        StudentProfile sp = access.currentStudent();
        return registrations.findByStudentId(sp.getId()).stream().map(r -> toDto(r.getDrive(), sp)).toList();
    }

    // ------------------------------------------------------------------ helpers
    private PlacementDrive find(Long id) { return drives.findById(id).orElseThrow(() -> new ResourceNotFoundException("Placement drive not found")); }

    private boolean isOpen(PlacementDrive d) {
        LocalDateTime deadline = d.getRegistrationDeadline() != null ? d.getRegistrationDeadline()
                : LocalDateTime.of(d.getDriveDate(), d.getStartTime());
        return deadline.isAfter(LocalDateTime.now());
    }

    /** Reasons why the student does not meet the drive criteria (empty when eligible). */
    public List<String> reasons(StudentProfile s, PlacementDrive d) {
        List<String> r = new ArrayList<>();
        if (!s.isPlacementEligible()) r.add("placement eligibility suspended by the placement office");
        if (d.getMinCgpa() != null && (s.getCgpa() == null || s.getCgpa().compareTo(d.getMinCgpa()) < 0)) r.add("CGPA below " + d.getMinCgpa());
        if (d.getMaxBacklogs() != null && s.getBacklogCount() != null && s.getBacklogCount() > d.getMaxBacklogs()) r.add("more than " + d.getMaxBacklogs() + " backlogs");
        if (d.getGraduationYear() != null && !d.getGraduationYear().equals(s.getGraduationYear())) r.add("graduation year must be " + d.getGraduationYear());
        return r;
    }

    private DriveDto toDto(PlacementDrive d, StudentProfile viewer) {
        Boolean registered = null;
        Boolean eligible = null;
        List<String> reasons = null;
        if (viewer != null) {
            registered = registrations.existsByDriveIdAndStudentId(d.getId(), viewer.getId());
            reasons = reasons(viewer, d);
            eligible = reasons.isEmpty();
        }
        return DriveDto.from(d, registrations.countByDriveId(d.getId()), isOpen(d), registered, eligible, reasons);
    }

    private void validate(DriveRequest req, boolean creating) {
        if (creating && req.driveDate().isBefore(LocalDate.now())) throw new BadRequestException("Drive date cannot be in the past");
        if (req.endTime() != null && !req.endTime().isAfter(req.startTime())) throw new BadRequestException("End time must be after the start time");
        if (req.registrationDeadline() != null && req.registrationDeadline().isAfter(LocalDateTime.of(req.driveDate(), req.startTime()))) {
            throw new BadRequestException("Registration deadline must be before the drive starts");
        }
    }

    private void apply(PlacementDrive d, DriveRequest req) {
        d.setName(req.name().trim());
        d.setCompany(req.companyId() == null ? null : companies.findById(req.companyId()).orElseThrow(() -> new BadRequestException("Unknown company")));
        d.setJobRole(blank(req.jobRole()));
        d.setDriveType(req.driveType());
        d.setDriveDate(req.driveDate());
        d.setStartTime(req.startTime());
        d.setEndTime(req.endTime());
        d.setVenue(blank(req.venue()));
        d.setMinCgpa(req.minCgpa());
        d.setMaxBacklogs(req.maxBacklogs());
        d.setGraduationYear(req.graduationYear());
        d.setEligibilityNotes(blank(req.eligibilityNotes()));
        d.setRegistrationDeadline(req.registrationDeadline());
        d.setDescription(blank(req.description()));
    }

    private void notifyAudience(PlacementDrive d) {
        String msg = d.getName() + " on " + d.getDriveDate() + " at " + d.getStartTime() + (d.getVenue() == null ? "" : " (" + d.getVenue() + ")") + ".";
        for (StudentProfile sp : students.findAll()) {
            if (sp.getUser().getStatus() != AccountStatus.ACTIVE || !reasons(sp, d).isEmpty()) continue;
            notifications.send(sp.getUser(), NotificationType.DRIVE_CREATED, "New placement event", msg, "/student/drives");
        }
        if (d.getCompany() != null) {
            for (RecruiterProfile r : recruiters.findByCompanyId(d.getCompany().getId())) {
                notifications.send(r.getUser(), NotificationType.DRIVE_CREATED, "Placement event scheduled", msg, "/recruiter/dashboard");
            }
        }
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
