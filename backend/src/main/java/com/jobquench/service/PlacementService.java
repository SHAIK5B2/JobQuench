package com.jobquench.service;

import com.jobquench.dto.PageResponse;
import com.jobquench.dto.PlacementDtos.*;
import com.jobquench.dto.StudentDtos.StudentSummaryDto;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.ApplicationStatus;
import com.jobquench.entity.enums.NotificationType;
import com.jobquench.entity.enums.PlacementStatus;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PlacementService {
    public static final List<PlacementStatus> PLACED = List.of(PlacementStatus.ACCEPTED, PlacementStatus.JOINED);

    private final PlacementRecordRepository placements;
    private final StudentProfileRepository students;
    private final CompanyRepository companies;
    private final JobRepository jobs;
    private final JobApplicationRepository applications;
    private final StudentService studentService;
    private final AccessService access;
    private final NotificationService notifications;
    private final AuditService audit;

    // ------------------------------------------------------------------ officer CRUD
    @Transactional(readOnly = true)
    public PageResponse<PlacementDto> search(String q, PlacementStatus status, Long departmentId, Long companyId, Long academicYearId,
                                             Integer graduationYear, Pageable pageable) {
        return PageResponse.of(placements.findAll(spec(q, status, departmentId, companyId, academicYearId, graduationYear, null), pageable),
                PlacementDto::from);
    }

    /** Used by reports: all records matching the filters. */
    @Transactional(readOnly = true)
    public List<PlacementRecord> findAll(String q, PlacementStatus status, Long departmentId, Long companyId, Long academicYearId,
                                         Integer graduationYear, String jobRole) {
        return placements.findAll(spec(q, status, departmentId, companyId, academicYearId, graduationYear, jobRole));
    }

    @Transactional(readOnly = true)
    public List<PlacementDto> mine() {
        StudentProfile sp = access.currentStudent();
        return placements.findByStudentIdOrderByCreatedAtDesc(sp.getId()).stream().map(PlacementDto::from).toList();
    }

    @Transactional
    public PlacementDto create(PlacementRequest req) {
        StudentProfile s = students.findById(req.studentId()).orElseThrow(() -> new BadRequestException("Unknown student"));
        Company c = companies.findById(req.companyId()).orElseThrow(() -> new BadRequestException("Unknown company"));
        validate(req, s, c, null);
        PlacementRecord p = new PlacementRecord();
        p.setStudent(s);
        p.setCompany(c);
        fill(p, req);
        p = placements.save(p);
        audit.log("PLACEMENT_CREATED", "PlacementRecord", p.getId(), s.getUser().getFullName() + " @ " + c.getName());
        return PlacementDto.from(p);
    }

    @Transactional
    public PlacementDto update(Long id, PlacementRequest req) {
        PlacementRecord p = placements.findById(id).orElseThrow(() -> new ResourceNotFoundException("Placement record not found"));
        StudentProfile s = students.findById(req.studentId()).orElseThrow(() -> new BadRequestException("Unknown student"));
        Company c = companies.findById(req.companyId()).orElseThrow(() -> new BadRequestException("Unknown company"));
        validate(req, s, c, id);
        p.setStudent(s);
        p.setCompany(c);
        fill(p, req);
        placements.save(p);
        audit.log("PLACEMENT_UPDATED", "PlacementRecord", id, p.getStatus().name());
        return PlacementDto.from(p);
    }

    @Transactional
    public void delete(Long id) {
        PlacementRecord p = placements.findById(id).orElseThrow(() -> new ResourceNotFoundException("Placement record not found"));
        placements.delete(p);
        audit.log("PLACEMENT_DELETED", "PlacementRecord", id, null);
    }

    /** state = PLACED | UNPLACED | SELECTED */
    @Transactional(readOnly = true)
    public PageResponse<StudentSummaryDto> studentsByState(String state, String q, Long departmentId, Pageable pageable) {
        Set<Long> placedIds = new HashSet<>(placements.findStudentIdsByStatusIn(PLACED));
        Set<Long> selectedIds = new HashSet<>(applications.findStudentIdsByStatusIn(List.of(ApplicationStatus.SELECTED, ApplicationStatus.OFFERED)));
        String st = state == null ? "PLACED" : state.toUpperCase();
        Specification<StudentProfile> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            Join<StudentProfile, User> user = root.join("user");
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(user.get("fullName")), like), cb.like(cb.lower(root.get("registrationNumber")), like)));
            }
            if (departmentId != null) ps.add(cb.equal(root.get("department").get("id"), departmentId));
            switch (st) {
                case "PLACED" -> ps.add(placedIds.isEmpty() ? cb.disjunction() : root.get("id").in(placedIds));
                case "SELECTED" -> ps.add(selectedIds.isEmpty() ? cb.disjunction() : root.get("id").in(selectedIds));
                case "UNPLACED" -> { if (!placedIds.isEmpty()) ps.add(cb.not(root.get("id").in(placedIds))); }
                default -> throw new BadRequestException("state must be PLACED, UNPLACED or SELECTED");
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return PageResponse.of(students.findAll(spec, pageable), p -> studentService.toSummary(p, placedIds.contains(p.getId())));
    }

    // ------------------------------------------------------------------ hooks from the application workflow
    @Transactional
    public PlacementRecord onOffer(JobApplication app) {
        return placements.findByApplicationId(app.getId()).orElseGet(() -> {
            Job j = app.getJob();
            if (placements.existsByStudentIdAndCompanyIdAndJobRoleIgnoreCase(app.getStudent().getId(), j.getCompany().getId(), j.getTitle())) {
                return placements.findByStudentIdOrderByCreatedAtDesc(app.getStudent().getId()).stream()
                        .filter(r -> r.getCompany().getId().equals(j.getCompany().getId()) && r.getJobRole().equalsIgnoreCase(j.getTitle()))
                        .findFirst().orElseThrow();
            }
            PlacementRecord p = new PlacementRecord();
            p.setStudent(app.getStudent());
            p.setCompany(j.getCompany());
            p.setJob(j);
            p.setApplication(app);
            p.setJobRole(j.getTitle());
            p.setSalaryPackage(j.getSalaryPackage());
            p.setOfferDate(LocalDate.now());
            p.setStatus(PlacementStatus.OFFERED);
            return placements.save(p);
        });
    }

    @Transactional
    public void onAccepted(JobApplication app) {
        PlacementRecord p = onOffer(app);
        boolean otherPlaced = placements.findByStudentIdOrderByCreatedAtDesc(app.getStudent().getId()).stream()
                .anyMatch(r -> !r.getId().equals(p.getId()) && r.isPlaced());
        if (otherPlaced) throw new ConflictException("You have already accepted another offer");
        p.setStatus(PlacementStatus.ACCEPTED);
        placements.save(p);
        notifications.sendToRole(RoleName.PLACEMENT_OFFICER, NotificationType.APPLICATION_STATUS, "Offer accepted",
                app.getStudent().getUser().getFullName() + " accepted the offer from " + app.getJob().getCompany().getName() + ".", "/officer/placements");
    }

    @Transactional
    public void onDeclined(JobApplication app) {
        PlacementRecord p = onOffer(app);
        p.setStatus(PlacementStatus.DECLINED);
        placements.save(p);
    }

    // ------------------------------------------------------------------ helpers
    private void validate(PlacementRequest req, StudentProfile s, Company c, Long selfId) {
        String role = req.jobRole().trim();
        boolean duplicate = placements.findByStudentIdOrderByCreatedAtDesc(s.getId()).stream()
                .anyMatch(r -> (selfId == null || !r.getId().equals(selfId)) && r.getCompany().getId().equals(c.getId())
                        && r.getJobRole().equalsIgnoreCase(role));
        if (duplicate) throw new ConflictException("A placement record for this student, company and role already exists");
        if (PLACED.contains(req.status())) {
            boolean otherPlaced = placements.findByStudentIdOrderByCreatedAtDesc(s.getId()).stream()
                    .anyMatch(r -> (selfId == null || !r.getId().equals(selfId)) && r.isPlaced());
            if (otherPlaced) throw new ConflictException("This student already has an accepted placement");
        }
        if (req.offerDate() != null && req.joiningDate() != null && req.joiningDate().isBefore(req.offerDate())) {
            throw new BadRequestException("Joining date cannot be before the offer date");
        }
        if (req.jobId() != null && !jobs.existsById(req.jobId())) throw new BadRequestException("Unknown job");
    }

    private void fill(PlacementRecord p, PlacementRequest req) {
        p.setJob(req.jobId() == null ? null : jobs.findById(req.jobId()).orElse(null));
        p.setJobRole(req.jobRole().trim());
        p.setSalaryPackage(req.salaryPackage());
        p.setOfferDate(req.offerDate());
        p.setJoiningDate(req.joiningDate());
        p.setStatus(req.status());
        p.setRemarks(req.remarks() == null || req.remarks().isBlank() ? null : req.remarks().trim());
    }

    private Specification<PlacementRecord> spec(String q, PlacementStatus status, Long departmentId, Long companyId, Long academicYearId,
                                                Integer graduationYear, String jobRole) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            Join<PlacementRecord, StudentProfile> student = root.join("student");
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                Join<StudentProfile, User> user = student.join("user");
                ps.add(cb.or(cb.like(cb.lower(user.get("fullName")), like), cb.like(cb.lower(student.get("registrationNumber")), like),
                        cb.like(cb.lower(root.get("jobRole")), like), cb.like(cb.lower(root.get("company").get("name")), like)));
            }
            if (status != null) ps.add(cb.equal(root.get("status"), status));
            if (departmentId != null) ps.add(cb.equal(student.get("department").get("id"), departmentId));
            if (companyId != null) ps.add(cb.equal(root.get("company").get("id"), companyId));
            if (academicYearId != null) ps.add(cb.equal(student.get("academicYear").get("id"), academicYearId));
            if (graduationYear != null) ps.add(cb.equal(student.get("graduationYear"), graduationYear));
            if (jobRole != null && !jobRole.isBlank()) ps.add(cb.equal(cb.lower(root.get("jobRole")), jobRole.trim().toLowerCase()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
