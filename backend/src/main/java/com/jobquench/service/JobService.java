package com.jobquench.service;

import com.jobquench.dto.EligibilityResult;
import com.jobquench.dto.JobDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.*;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import com.jobquench.security.SecurityUtils;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobService {
    private final JobRepository jobs;
    private final CompanyRepository companies;
    private final SkillRepository skills;
    private final DepartmentRepository departments;
    private final StudentProfileRepository students;
    private final JobApplicationRepository applications;
    private final AccessService access;
    private final EligibilityService eligibility;
    private final NotificationService notifications;
    private final SettingsService settings;
    private final AuditService audit;

    public record Filter(String q, JobStatus status, Long companyId, String location, EmploymentType employmentType,
                         Long departmentId, Boolean eligibleOnly) {
    }

    // ------------------------------------------------------------------ queries
    @Transactional(readOnly = true)
    public PageResponse<JobDto> list(Filter f, int page, int size, String sort, Pageable staffPageable) {
        if (access.isStudent()) return listForStudent(f, page, size, sort);
        Long scopeCompany = null;
        if (access.isRecruiter()) {
            scopeCompany = access.recruiterCompanyIdOrNull();
            if (scopeCompany == null) return new PageResponse<>(List.of(), 0, size, 0, 0);
        }
        Specification<Job> spec = spec(f, scopeCompany, false);
        return PageResponse.of(jobs.findAll(spec, staffPageable), j -> toDto(j, null, Map.of()));
    }

    private PageResponse<JobDto> listForStudent(Filter f, int page, int size, String sort) {
        StudentProfile sp = access.currentStudent();
        Map<Long, JobApplication> mine = applications.findByStudentId(sp.getId()).stream()
                .collect(Collectors.toMap(a -> a.getJob().getId(), a -> a, (a, b) -> a));
        List<JobDto> all = new ArrayList<>();
        for (Job j : jobs.findAll(spec(f, null, true))) {
            if (f.departmentId() != null && !j.getEligibleDepartments().isEmpty()
                    && j.getEligibleDepartments().stream().noneMatch(d -> d.getId().equals(f.departmentId()))) continue;
            JobDto dto = toDto(j, sp, mine);
            if (Boolean.TRUE.equals(f.eligibleOnly()) && !dto.match().eligible()) continue;
            all.add(dto);
        }
        Comparator<JobDto> cmp = switch (sort == null ? "match,desc" : sort) {
            case "deadline,asc" -> Comparator.comparing(JobDto::applicationDeadline);
            case "salaryPackage,desc" -> Comparator.comparing((JobDto d) -> d.salaryPackage() == null ? java.math.BigDecimal.ZERO : d.salaryPackage()).reversed();
            case "createdAt,desc" -> Comparator.comparing(JobDto::createdAt).reversed();
            default -> Comparator.comparingInt((JobDto d) -> d.match().matchPercentage()).reversed()
                    .thenComparing(JobDto::applicationDeadline);
        };
        all.sort(cmp);
        return PageResponse.ofList(all, Math.max(page, 0), Math.min(Math.max(size, 1), 100));
    }

    @Transactional(readOnly = true)
    public JobDto get(Long id) {
        Job j = find(id);
        if (access.isStudent()) {
            StudentProfile sp = access.currentStudent();
            Optional<JobApplication> app = applications.findByJobIdAndStudentId(id, sp.getId());
            if (j.getStatus() != JobStatus.OPEN && app.isEmpty()) throw new ResourceNotFoundException("Job not found");
            Map<Long, JobApplication> mine = new HashMap<>();
            app.ifPresent(a -> mine.put(id, a));
            return toDto(j, sp, mine);
        }
        requireManage(j);
        return toDto(j, null, Map.of());
    }

    @Transactional(readOnly = true)
    public EligibilityResult eligibility(Long jobId) {
        Job j = find(jobId);
        return eligibility.evaluate(access.currentStudent(), j);
    }

    @Transactional(readOnly = true)
    public List<JobDto> recommended(int limit) {
        StudentProfile sp = access.currentStudent();
        Map<Long, JobApplication> mine = applications.findByStudentId(sp.getId()).stream()
                .collect(Collectors.toMap(a -> a.getJob().getId(), a -> a, (a, b) -> a));
        return jobs.findAll(spec(new Filter(null, null, null, null, null, null, null), null, true)).stream()
                .filter(j -> !mine.containsKey(j.getId()))
                .map(j -> toDto(j, sp, mine))
                .filter(d -> d.match().eligible())
                .sorted(Comparator.comparingInt((JobDto d) -> d.match().matchPercentage()).reversed())
                .limit(Math.max(1, Math.min(limit, 50))).toList();
    }

    // ------------------------------------------------------------------ commands
    @Transactional
    public JobDto create(JobRequest req) {
        User user = access.currentUser();
        Company company = resolveCompany(req.companyId());
        Job j = new Job();
        j.setPostedBy(user);
        j.setCompany(company);
        j.setStatus(JobStatus.DRAFT);
        apply(j, req);
        if (req.submit()) {
            requireApprovedCompany(company);
            j.setStatus(JobStatus.PENDING_APPROVAL);
        }
        j = jobs.save(j);
        if (req.submit()) notifyOfficersOfSubmission(j);
        audit.log("JOB_CREATED", "Job", j.getId(), j.getTitle() + " [" + j.getStatus() + "]");
        return toDto(j, null, Map.of());
    }

    @Transactional
    public JobDto update(Long id, JobRequest req) {
        Job j = find(id);
        requireManage(j);
        if (j.getStatus() == JobStatus.CLOSED) throw new ConflictException("Closed jobs cannot be edited. Create a new posting instead.");
        boolean staff = access.isStaff();
        apply(j, req);
        if (!staff) {
            // recruiters must have every change to a published or pending posting re-approved
            if (j.getStatus() == JobStatus.APPROVED || j.getStatus() == JobStatus.OPEN || j.getStatus() == JobStatus.PENDING_APPROVAL) {
                j.setStatus(JobStatus.PENDING_APPROVAL);
                j.setReviewRemarks(null);
                notifyOfficersOfSubmission(j);
            } else if (req.submit()) {
                requireApprovedCompany(j.getCompany());
                j.setStatus(JobStatus.PENDING_APPROVAL);
                j.setReviewRemarks(null);
                notifyOfficersOfSubmission(j);
            }
        } else if (req.submit() && (j.getStatus() == JobStatus.DRAFT || j.getStatus() == JobStatus.REJECTED)) {
            j.setStatus(JobStatus.PENDING_APPROVAL);
            notifyOfficersOfSubmission(j);
        }
        jobs.save(j);
        audit.log("JOB_UPDATED", "Job", j.getId(), j.getTitle() + " [" + j.getStatus() + "]");
        return toDto(j, null, Map.of());
    }

    @Transactional
    public JobDto submit(Long id) {
        Job j = find(id);
        requireManage(j);
        if (j.getStatus() != JobStatus.DRAFT && j.getStatus() != JobStatus.REJECTED) {
            throw new ConflictException("Only draft or rejected jobs can be submitted for approval");
        }
        requireApprovedCompany(j.getCompany());
        if (j.getApplicationDeadline().isBefore(LocalDateTime.now())) throw new BadRequestException("Application deadline is in the past. Edit the job first.");
        j.setStatus(JobStatus.PENDING_APPROVAL);
        j.setReviewRemarks(null);
        jobs.save(j);
        notifyOfficersOfSubmission(j);
        audit.log("JOB_SUBMITTED", "Job", id, j.getTitle());
        return toDto(j, null, Map.of());
    }

    @Transactional
    public JobDto approve(Long id, ReviewRequest req) {
        Job j = find(id);
        if (j.getPostedBy().getId().equals(SecurityUtils.currentUserId())) {
            throw new ForbiddenException("You cannot approve a job posting that you created");
        }
        if (j.getStatus() != JobStatus.PENDING_APPROVAL) throw new ConflictException("Only jobs pending approval can be approved");
        if (j.getApplicationDeadline().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("The application deadline has already passed. Ask the recruiter to extend it.");
        }
        boolean publish = req == null || req.publishNow() == null || req.publishNow();
        j.setStatus(publish ? JobStatus.OPEN : JobStatus.APPROVED);
        j.setReviewedBy(access.currentUser());
        j.setReviewedAt(LocalDateTime.now());
        j.setReviewRemarks(req == null || req.remarks() == null || req.remarks().isBlank() ? null : req.remarks().trim());
        jobs.save(j);
        notifications.send(j.getPostedBy(), NotificationType.JOB_APPROVED, "Job approved",
                "\"" + j.getTitle() + "\" has been approved" + (publish ? " and is now open for applications." : "."), "/recruiter/jobs");
        if (publish) publishToStudents(j);
        audit.log("JOB_APPROVED", "Job", id, j.getTitle());
        return toDto(j, null, Map.of());
    }

    @Transactional
    public JobDto reject(Long id, ReviewRequest req) {
        Job j = find(id);
        if (j.getStatus() != JobStatus.PENDING_APPROVAL) throw new ConflictException("Only jobs pending approval can be rejected");
        if (req == null || req.remarks() == null || req.remarks().isBlank()) throw new BadRequestException("Please provide a reason for rejection");
        j.setStatus(JobStatus.REJECTED);
        j.setReviewedBy(access.currentUser());
        j.setReviewedAt(LocalDateTime.now());
        j.setReviewRemarks(req.remarks().trim());
        jobs.save(j);
        notifications.send(j.getPostedBy(), NotificationType.JOB_REJECTED, "Job rejected",
                "\"" + j.getTitle() + "\" was rejected: " + j.getReviewRemarks(), "/recruiter/jobs");
        audit.log("JOB_REJECTED", "Job", id, j.getReviewRemarks());
        return toDto(j, null, Map.of());
    }

    @Transactional
    public JobDto open(Long id) {
        Job j = find(id);
        requireManage(j);
        if (j.getStatus() != JobStatus.APPROVED) throw new ConflictException("Only approved jobs can be opened");
        if (j.getApplicationDeadline().isBefore(LocalDateTime.now())) throw new BadRequestException("The application deadline has passed");
        j.setStatus(JobStatus.OPEN);
        jobs.save(j);
        publishToStudents(j);
        audit.log("JOB_OPENED", "Job", id, j.getTitle());
        return toDto(j, null, Map.of());
    }

    @Transactional
    public JobDto close(Long id) {
        Job j = find(id);
        requireManage(j);
        if (j.getStatus() != JobStatus.OPEN && j.getStatus() != JobStatus.APPROVED) throw new ConflictException("Only open or approved jobs can be closed");
        j.setStatus(JobStatus.CLOSED);
        jobs.save(j);
        audit.log("JOB_CLOSED", "Job", id, j.getTitle());
        return toDto(j, null, Map.of());
    }

    @Transactional
    public void delete(Long id) {
        Job j = find(id);
        requireManage(j);
        if (applications.countByJobId(id) > 0) throw new ConflictException("This job already has applications. Close it instead of deleting.");
        jobs.delete(j);
        audit.log("JOB_DELETED", "Job", id, j.getTitle());
    }

    // ------------------------------------------------------------------ scheduler hooks
    /** Closes every open/approved job whose application deadline has passed. Returns the number of closed jobs. */
    @Transactional
    public int closeExpiredJobs() {
        LocalDateTime now = LocalDateTime.now();
        int count = 0;
        for (JobStatus s : List.of(JobStatus.OPEN, JobStatus.APPROVED)) {
            for (Job j : jobs.findByStatusAndApplicationDeadlineBefore(s, now)) {
                j.setStatus(JobStatus.CLOSED);
                jobs.save(j);
                notifications.send(j.getPostedBy(), NotificationType.SYSTEM, "Job closed automatically",
                        "\"" + j.getTitle() + "\" closed because its application deadline passed.", "/recruiter/jobs");
                count++;
            }
        }
        return count;
    }

    /** Notifies eligible students who have not applied yet about jobs closing soon. */
    @Transactional
    public int sendDeadlineReminders() {
        int days = Math.max(1, settings.getInt(SettingsService.DEADLINE_DAYS));
        LocalDateTime now = LocalDateTime.now();
        int sent = 0;
        List<Job> closing = jobs.findByStatusAndApplicationDeadlineBetweenAndDeadlineNotifiedFalse(JobStatus.OPEN, now, now.plusDays(days));
        for (Job j : closing) {
            for (StudentProfile sp : students.findAll()) {
                if (applications.existsByJobIdAndStudentId(j.getId(), sp.getId())) continue;
                if (!eligibility.evaluate(sp, j).eligible()) continue;
                notifications.send(sp.getUser(), NotificationType.DEADLINE_APPROACHING, "Application deadline approaching",
                        "\"" + j.getTitle() + "\" at " + j.getCompany().getName() + " closes on " + j.getApplicationDeadline().toLocalDate() + ".",
                        "/student/jobs/" + j.getId());
                sent++;
            }
            j.setDeadlineNotified(true);
            jobs.save(j);
        }
        return sent;
    }

    // ------------------------------------------------------------------ helpers
    public Job find(Long id) { return jobs.findById(id).orElseThrow(() -> new ResourceNotFoundException("Job not found")); }

    private void requireManage(Job j) {
        if (access.isStaff()) return;
        Long own = access.recruiterCompanyIdOrNull();
        if (own == null || !own.equals(j.getCompany().getId())) {
            throw new ForbiddenException("You can only manage your own company's job postings");
        }
    }

    private Company resolveCompany(Long requestedId) {
        if (access.isRecruiter()) return access.currentCompany();
        if (requestedId == null) throw new BadRequestException("companyId is required");
        return companies.findById(requestedId).orElseThrow(() -> new BadRequestException("Unknown company"));
    }

    private void requireApprovedCompany(Company c) {
        if (c.getStatus() != CompanyStatus.APPROVED) {
            throw new ConflictException("Your company profile must be verified by the placement office before jobs can be submitted for approval");
        }
    }

    private void apply(Job j, JobRequest req) {
        j.setTitle(req.title().trim());
        j.setDescription(req.description().trim());
        j.setResponsibilities(blank(req.responsibilities()));
        j.setRequiredQualification(blank(req.requiredQualification()));
        j.setMinCgpa(req.minCgpa());
        j.setMaxBacklogs(req.maxBacklogs());
        j.setGraduationYear(req.graduationYear());
        j.setLocation(blank(req.location()));
        j.setEmploymentType(req.employmentType());
        j.setSalaryPackage(req.salaryPackage());
        j.setApplicationDeadline(req.applicationDeadline());
        j.setVacancies(req.vacancies());
        j.setInterviewProcess(blank(req.interviewProcess()));
        j.setDeadlineNotified(false);

        Set<Skill> skillSet = new HashSet<>();
        if (req.requiredSkills() != null) {
            Set<String> seen = new HashSet<>();
            for (String raw : req.requiredSkills()) {
                final String name = raw.trim();
                if (name.isEmpty() || !seen.add(name.toLowerCase())) continue;
                skillSet.add(skills.findByNameIgnoreCase(name).orElseGet(() -> skills.save(new Skill(name, SkillCategory.TECHNICAL))));
            }
        }
        j.getRequiredSkills().clear();
        j.getRequiredSkills().addAll(skillSet);

        Set<Department> deptSet = new HashSet<>();
        if (req.eligibleDepartmentIds() != null) {
            for (Long depId : req.eligibleDepartmentIds()) {
                deptSet.add(departments.findById(depId).orElseThrow(() -> new BadRequestException("Unknown department id " + depId)));
            }
        }
        j.getEligibleDepartments().clear();
        j.getEligibleDepartments().addAll(deptSet);
    }

    private void notifyOfficersOfSubmission(Job j) {
        notifications.sendToRole(RoleName.PLACEMENT_OFFICER, NotificationType.JOB_SUBMITTED, "Job awaiting approval",
                j.getCompany().getName() + " submitted \"" + j.getTitle() + "\" for approval.", "/officer/jobs");
    }

    private void publishToStudents(Job j) {
        for (StudentProfile sp : students.findAll()) {
            if (sp.getUser().getStatus() != AccountStatus.ACTIVE) continue;
            if (!eligibility.evaluate(sp, j).eligible()) continue;
            notifications.send(sp.getUser(), NotificationType.JOB_PUBLISHED, "New job matches your profile",
                    j.getTitle() + " at " + j.getCompany().getName() + " - apply before " + j.getApplicationDeadline().toLocalDate() + ".",
                    "/student/jobs/" + j.getId());
        }
    }

    private Specification<Job> spec(Filter f, Long companyScope, boolean studentView) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (studentView) {
                ps.add(cb.equal(root.get("status"), JobStatus.OPEN));
                ps.add(cb.greaterThan(root.get("applicationDeadline"), LocalDateTime.now()));
            }
            if (companyScope != null) ps.add(cb.equal(root.get("company").get("id"), companyScope));
            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("title")), like), cb.like(cb.lower(root.get("company").get("name")), like),
                        cb.like(cb.lower(root.get("location")), like)));
            }
            if (f.status() != null && !studentView) ps.add(cb.equal(root.get("status"), f.status()));
            if (f.companyId() != null) ps.add(cb.equal(root.get("company").get("id"), f.companyId()));
            if (f.location() != null && !f.location().isBlank()) {
                ps.add(cb.like(cb.lower(root.get("location")), "%" + f.location().trim().toLowerCase() + "%"));
            }
            if (f.employmentType() != null) ps.add(cb.equal(root.get("employmentType"), f.employmentType()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    private JobDto toDto(Job j, StudentProfile viewer, Map<Long, JobApplication> myApplications) {
        MatchSummary match = null;
        if (viewer != null) {
            EligibilityResult r = eligibility.evaluate(viewer, j);
            match = new MatchSummary(r.eligible(), r.matchPercentage(), r.missingSkills(), r.reasons());
        }
        JobApplication app = myApplications.get(j.getId());
        return JobDto.from(j, applications.countByJobId(j.getId()), match, app == null ? null : app.getStatus(), app == null ? null : app.getId());
    }

    private static String blank(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
