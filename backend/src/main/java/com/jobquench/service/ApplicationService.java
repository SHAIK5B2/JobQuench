package com.jobquench.service;

import com.jobquench.dto.ApplicationDtos.*;
import com.jobquench.dto.DocumentDtos.DocumentDto;
import com.jobquench.dto.EligibilityResult;
import com.jobquench.dto.InterviewDtos.InterviewDto;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.*;
import com.jobquench.exception.BadRequestException;
import com.jobquench.exception.ConflictException;
import com.jobquench.exception.ForbiddenException;
import com.jobquench.exception.ResourceNotFoundException;
import com.jobquench.repository.*;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static com.jobquench.entity.enums.ApplicationStatus.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApplicationService {

    /** Allowed status transitions (the workflow state machine). */
    public static final Map<ApplicationStatus, Set<ApplicationStatus>> TRANSITIONS = Map.of(
            APPLIED, Set.of(UNDER_REVIEW, SHORTLISTED, REJECTED, WITHDRAWN),
            UNDER_REVIEW, Set.of(SHORTLISTED, REJECTED, WITHDRAWN),
            SHORTLISTED, Set.of(INTERVIEW_SCHEDULED, SELECTED, REJECTED, WITHDRAWN),
            INTERVIEW_SCHEDULED, Set.of(SHORTLISTED, SELECTED, REJECTED, WITHDRAWN),
            SELECTED, Set.of(OFFERED, REJECTED),
            OFFERED, Set.of(ACCEPTED, DECLINED),
            ACCEPTED, Set.of(),
            DECLINED, Set.of(),
            REJECTED, Set.of(),
            WITHDRAWN, Set.of()
    );

    private static final Set<ApplicationStatus> STUDENT_ACTIONS = Set.of(WITHDRAWN, ACCEPTED, DECLINED);

    private final JobApplicationRepository applications;
    private final ApplicationStatusHistoryRepository histories;
    private final ApplicationDocumentRepository applicationDocuments;
    private final JobRepository jobs;
    private final ResumeRepository resumes;
    private final DocumentRepository documents;
    private final RecruiterProfileRepository recruiters;
    private final InterviewRepository interviews;
    private final AccessService access;
    private final EligibilityService eligibility;
    private final StudentService studentService;
    private final PlacementService placementService;
    private final NotificationService notifications;
    private final SettingsService settings;
    private final AuditService audit;

    // ------------------------------------------------------------------ student actions
    @Transactional
    public ApplicationDto apply(ApplyRequest req) {
        StudentProfile sp = access.currentStudent();
        Job job = jobs.findById(req.jobId()).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        if (job.getStatus() != JobStatus.OPEN) {
            throw new ConflictException("This job is not open for applications");
        }
        if (job.getApplicationDeadline().isBefore(LocalDateTime.now())) {
            throw new ConflictException("The application deadline has passed");
        }

        EligibilityResult result = eligibility.evaluate(sp, job);
        if (!result.eligible()) {
            throw new ForbiddenException("You are not eligible for this job: " + String.join("; ", result.reasons()));
        }

        Resume resume;
        if (req.resumeId() != null) {
            resume = resumes.findById(req.resumeId())
                    .filter(r -> r.getStudent().getId().equals(sp.getId()))
                    .orElseThrow(() -> new BadRequestException("Selected resume was not found"));
        } else {
            resume = resumes.findFirstByStudentIdAndActiveTrueOrderByCreatedAtDesc(sp.getId())
                    .orElseThrow(() -> new BadRequestException("Please upload a resume before applying"));
        }

        JobApplication app = applications.findByJobIdAndStudentId(job.getId(), sp.getId()).orElse(null);
        ApplicationStatus previous = null;
        if (app != null) {
            if (app.getStatus() != WITHDRAWN) {
                throw new ConflictException("You have already applied for this job");
            }
            previous = WITHDRAWN;
        } else {
            app = new JobApplication();
            app.setJob(job);
            app.setStudent(sp);
        }

        app.setResume(resume);
        app.setCoverNote(req.coverNote() == null || req.coverNote().isBlank() ? null : req.coverNote().trim());
        app.setStatus(APPLIED);
        app.setMatchPercentage(result.matchPercentage());
        app.setAppliedAt(LocalDateTime.now());
        app = applications.save(app);

        applicationDocuments.deleteAll(applicationDocuments.findByApplicationId(app.getId()));
        if (req.documentIds() != null) {
            for (Long docId : new LinkedHashSet<>(req.documentIds())) {
                Document d = documents.findById(docId)
                        .orElseThrow(() -> new BadRequestException("Unknown document " + docId));
                if (!d.getOwner().getId().equals(sp.getUser().getId())) {
                    throw new BadRequestException("Document " + docId + " is not yours");
                }
                ApplicationDocument ad = new ApplicationDocument();
                ad.setApplication(app);
                ad.setDocument(d);
                applicationDocuments.save(ad);
            }
        }

        recordHistory(app, previous, APPLIED, sp.getUser(), "Application submitted");
        notifyCompanyRecruiters(job, "New application", sp.getUser().getFullName() + " applied for \"" + job.getTitle() + "\".");

        User studentUser = sp.getUser();
        log.info("Notifying student after apply -> appId={}, studentUserId={}, email={}",
                app.getId(), studentUser != null ? studentUser.getId() : null, studentUser != null ? studentUser.getEmail() : null);
        notifications.send(
                studentUser,
                NotificationType.APPLICATION_STATUS,
                "Application submitted",
                "Your application for \"" + job.getTitle() + "\" at " + job.getCompany().getName() + " was received.",
                "/student/applications"
        );

        audit.log("APPLICATION_SUBMITTED", "JobApplication", app.getId(), job.getTitle());
        return toDto(app);
    }

    @Transactional
    public ApplicationDto withdraw(Long id) {
        JobApplication app = find(id);
        StudentProfile sp = access.currentStudent();
        if (!app.getStudent().getId().equals(sp.getId())) {
            throw new ForbiddenException("You can only withdraw your own applications");
        }
        return changeStatusAs(app, WITHDRAWN, "Withdrawn by the student", sp.getUser(), true);
    }

    // ------------------------------------------------------------------ status workflow
    @Transactional
    public ApplicationDto updateStatus(Long id, StatusUpdateRequest req) {
        JobApplication app = find(id);
        ApplicationStatus target = req.status();
        boolean student = access.isStudent();
        if (student) {
            if (!app.getStudent().getUser().getId().equals(access.currentUser().getId())) {
                throw new ForbiddenException("You can only update your own applications");
            }
            if (!STUDENT_ACTIONS.contains(target)) {
                throw new ForbiddenException("Students can only withdraw, accept or decline");
            }
        } else {
            requireCompanyAccess(app);
            if (STUDENT_ACTIONS.contains(target)) {
                throw new ForbiddenException("Only the student can withdraw, accept or decline an application");
            }
        }
        return changeStatusAs(app, target, req.remarks(), access.currentUser(), student);
    }

    private ApplicationDto changeStatusAs(JobApplication app, ApplicationStatus target, String remarks, User actor, boolean byStudent) {
        if (target == WITHDRAWN) {
            if (!settings.getBoolean(SettingsService.ALLOW_WITHDRAW)) {
                throw new ForbiddenException("Withdrawing applications is currently disabled");
            }
            if (app.getJob().getApplicationDeadline().isBefore(LocalDateTime.now())) {
                throw new ConflictException("Applications can only be withdrawn before the deadline");
            }
        }
        applyTransition(app, target, remarks, actor);
        return toDto(app);
    }

    /** Validates and performs a status transition, records history, triggers side effects and notifications. */
    @Transactional
    public void applyTransition(JobApplication app, ApplicationStatus target, String remarks, User actor) {
        ApplicationStatus from = app.getStatus();
        if (from == target) {
            throw new ConflictException("Application is already " + target);
        }
        if (!TRANSITIONS.getOrDefault(from, Set.of()).contains(target)) {
            throw new BadRequestException("Invalid status change: " + from + " -> " + target);
        }

        switch (target) {
            case OFFERED -> placementService.onOffer(app);
            case ACCEPTED -> placementService.onAccepted(app);
            case DECLINED -> placementService.onDeclined(app);
            default -> { }
        }

        app.setStatus(target);
        applications.save(app);
        recordHistory(app, from, target, actor, remarks);

        Job job = app.getJob();
        boolean actorIsStudent = actor != null && actor.getId().equals(app.getStudent().getUser().getId());
        if (!actorIsStudent) {
            User studentUser = app.getStudent().getUser();
            log.info("Notifying student on status transition -> appId={}, target={}, email={}",
                    app.getId(), target, studentUser != null ? studentUser.getEmail() : null);
            notifications.send(
                    studentUser,
                    NotificationType.APPLICATION_STATUS,
                    "Application " + pretty(target),
                    "Your application for \"" + job.getTitle() + "\" at " + job.getCompany().getName() + " is now " + pretty(target)
                            + (remarks == null || remarks.isBlank() ? "." : ": " + remarks),
                    "/student/applications"
            );
        } else {
            notifyCompanyRecruiters(
                    job,
                    "Candidate update",
                    app.getStudent().getUser().getFullName() + " changed the application for \""
                            + job.getTitle() + "\" to " + pretty(target) + "."
            );
        }

        audit.log("APPLICATION_" + target, "JobApplication", app.getId(), remarks);
    }

    // ------------------------------------------------------------------ queries
    @Transactional(readOnly = true)
    public PageResponse<ApplicationDto> mine(Pageable pageable) {
        StudentProfile sp = access.currentStudent();
        return PageResponse.of(applications.findByStudentId(sp.getId(), pageable), this::toDto);
    }

    @Transactional(readOnly = true)
    public ApplicationDetailDto detail(Long id) {
        JobApplication app = find(id);
        if (access.isStudent()) {
            if (!app.getStudent().getUser().getId().equals(access.currentUser().getId())) {
                throw new ForbiddenException("Not your application");
            }
        } else {
            requireCompanyAccess(app);
        }
        List<DocumentDto> docs = applicationDocuments.findByApplicationId(id).stream()
                .map(ad -> DocumentDto.from(ad.getDocument())).toList();
        List<InterviewDto> ivs = interviews.findByApplicationId(id).stream()
                .map(InterviewDto::from).toList();
        List<HistoryDto> hist = histories.findByApplicationIdOrderByCreatedAtAscIdAsc(id).stream()
                .map(HistoryDto::from).toList();
        return new ApplicationDetailDto(
                toDto(app),
                studentService.toDto(app.getStudent()),
                hist,
                docs,
                ivs,
                eligibility.evaluate(app.getStudent(), app.getJob())
        );
    }

    @Transactional(readOnly = true)
    public List<HistoryDto> history(Long id) {
        JobApplication app = find(id);
        if (access.isStudent()) {
            if (!app.getStudent().getUser().getId().equals(access.currentUser().getId())) {
                throw new ForbiddenException("Not your application");
            }
        } else {
            requireCompanyAccess(app);
        }
        return histories.findByApplicationIdOrderByCreatedAtAscIdAsc(id).stream()
                .map(HistoryDto::from).toList();
    }

    public record Filter(
            String q,
            ApplicationStatus status,
            Long jobId,
            Long companyId,
            Long departmentId,
            BigDecimal minCgpa,
            Integer maxBacklogs,
            String skill
    ) { }

    /** Applicants of one job (recruiters: own company only; staff: any). */
    @Transactional(readOnly = true)
    public PageResponse<ApplicationDto> forJob(Long jobId, Filter f, Pageable pageable) {
        Job job = jobs.findById(jobId).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        access.requireCompanyAccess(job.getCompany());
        Filter scoped = new Filter(f.q(), f.status(), jobId, null, f.departmentId(), f.minCgpa(), f.maxBacklogs(), f.skill());
        return PageResponse.of(applications.findAll(spec(scoped, null), pageable), this::toDto);
    }

    /** All applications visible to the caller (recruiter: own company, staff: everything). */
    @Transactional(readOnly = true)
    public PageResponse<ApplicationDto> search(Filter f, Pageable pageable) {
        Long scope = null;
        if (!access.isStaff()) {
            scope = access.recruiterCompanyIdOrNull();
            if (scope == null) {
                throw new ForbiddenException("No company linked to your account");
            }
        }
        return PageResponse.of(applications.findAll(spec(f, scope), pageable), this::toDto);
    }

    @Transactional
    public int notifyApplicants(Long jobId, NotifyApplicantsRequest req) {
        Job job = jobs.findById(jobId).orElseThrow(() -> new ResourceNotFoundException("Job not found"));
        access.requireCompanyAccess(job.getCompany());
        List<JobApplication> jobApps = applications.findByJobId(jobId);
        log.info("notifyApplicants -> jobId={}, totalApps={}, filterStatus={}", jobId, jobApps.size(), req.status());

        int n = 0;
        for (JobApplication a : jobApps) {
            if (a.getStatus() == WITHDRAWN) continue;
            if (req.status() != null && a.getStatus() != req.status()) continue;
            notifications.send(
                    a.getStudent().getUser(),
                    NotificationType.APPLICATION_STATUS,
                    req.title(),
                    req.message(),
                    "/student/applications"
            );
            n++;
        }
        audit.log("APPLICANTS_NOTIFIED", "Job", jobId, req.title() + " (" + n + ")");
        return n;
    }

    // ------------------------------------------------------------------ helpers
    public JobApplication find(Long id) {
        return applications.findById(id).orElseThrow(() -> new ResourceNotFoundException("Application not found"));
    }

    private void requireCompanyAccess(JobApplication app) {
        access.requireCompanyAccess(app.getJob().getCompany());
    }

    private void recordHistory(JobApplication app, ApplicationStatus from, ApplicationStatus to, User actor, String remarks) {
        ApplicationStatusHistory h = new ApplicationStatusHistory();
        h.setApplication(app);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(actor);
        h.setRemarks(remarks == null || remarks.isBlank() ? null : remarks.trim());
        histories.save(h);
    }

    private void notifyCompanyRecruiters(Job job, String title, String message) {
        Set<Long> sent = new HashSet<>();
        if (job.getPostedBy().getStatus() == AccountStatus.ACTIVE && sent.add(job.getPostedBy().getId())) {
            notifications.send(
                    job.getPostedBy(),
                    NotificationType.APPLICATION_RECEIVED,
                    title,
                    message,
                    "/recruiter/jobs/" + job.getId() + "/applicants"
            );
        }
        for (RecruiterProfile r : recruiters.findByCompanyId(job.getCompany().getId())) {
            if (r.getUser().getStatus() == AccountStatus.ACTIVE && sent.add(r.getUser().getId())) {
                notifications.send(
                        r.getUser(),
                        NotificationType.APPLICATION_RECEIVED,
                        title,
                        message,
                        "/recruiter/jobs/" + job.getId() + "/applicants"
                );
            }
        }
    }

    private ApplicationDto toDto(JobApplication a) {
        boolean canWithdraw = settings.getBoolean(SettingsService.ALLOW_WITHDRAW)
                && (a.getStatus() == APPLIED || a.getStatus() == UNDER_REVIEW || a.getStatus() == SHORTLISTED)
                && a.getJob().getApplicationDeadline().isAfter(LocalDateTime.now());
        return ApplicationDto.from(a, canWithdraw);
    }

    private static String pretty(ApplicationStatus s) {
        return s.name().replace('_', ' ').toLowerCase();
    }

    private Specification<JobApplication> spec(Filter f, Long companyScope) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            Join<JobApplication, StudentProfile> student = root.join("student");
            Join<JobApplication, Job> job = root.join("job");
            if (companyScope != null) ps.add(cb.equal(job.get("company").get("id"), companyScope));
            if (f.companyId() != null) ps.add(cb.equal(job.get("company").get("id"), f.companyId()));
            if (f.jobId() != null) ps.add(cb.equal(job.get("id"), f.jobId()));
            if (f.status() != null) ps.add(cb.equal(root.get("status"), f.status()));
            if (f.departmentId() != null) ps.add(cb.equal(student.get("department").get("id"), f.departmentId()));
            if (f.minCgpa() != null) ps.add(cb.greaterThanOrEqualTo(student.get("cgpa"), f.minCgpa()));
            if (f.maxBacklogs() != null) ps.add(cb.lessThanOrEqualTo(student.get("backlogCount"), f.maxBacklogs()));
            if (f.q() != null && !f.q().isBlank()) {
                String like = "%" + f.q().trim().toLowerCase() + "%";
                Join<StudentProfile, User> user = student.join("user");
                ps.add(cb.or(
                        cb.like(cb.lower(user.get("fullName")), like),
                        cb.like(cb.lower(user.get("email")), like),
                        cb.like(cb.lower(student.get("registrationNumber")), like),
                        cb.like(cb.lower(job.get("title")), like)
                ));
            }
            if (f.skill() != null && !f.skill().isBlank()) {
                var sub = query.subquery(Long.class);
                Root<StudentSkill> ss = sub.from(StudentSkill.class);
                sub.select(ss.get("id")).where(
                        cb.equal(ss.get("student").get("id"), student.get("id")),
                        cb.equal(cb.lower(ss.get("skill").get("name")), f.skill().trim().toLowerCase())
                );
                ps.add(cb.exists(sub));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}