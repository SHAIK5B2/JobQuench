package com.jobquench.service;

import com.jobquench.dto.InterviewDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.*;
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

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class InterviewService {
    private static final List<InterviewStatus> ACTIVE = List.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED);

    private final InterviewRepository interviews;
    private final JobApplicationRepository applications;
    private final RecruiterProfileRepository recruiters;
    private final ApplicationService applicationService;
    private final AccessService access;
    private final NotificationService notifications;
    private final SettingsService settings;
    private final AuditService audit;

    // ------------------------------------------------------------------ commands
    @Transactional
    public InterviewDto schedule(InterviewRequest req) {
        JobApplication app = applications.findById(req.applicationId()).orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        access.requireCompanyAccess(app.getJob().getCompany());
        if (app.getStatus() != ApplicationStatus.SHORTLISTED && app.getStatus() != ApplicationStatus.INTERVIEW_SCHEDULED) {
            throw new ConflictException("Shortlist the candidate before scheduling an interview (current status: " + app.getStatus() + ")");
        }
        validateTimes(req.interviewDate(), req.startTime(), req.endTime());
        checkConflicts(null, app.getStudent().getId(), app.getJob().getCompany().getId(), req.interviewer(), req.interviewDate(), req.startTime(), req.endTime());

        Interview i = new Interview();
        i.setApplication(app);
        i.setStudent(app.getStudent());
        i.setCompany(app.getJob().getCompany());
        i.setJob(app.getJob());
        i.setCreatedBy(access.currentUser());
        fill(i, req.roundName(), req.interviewDate(), req.startTime(), req.endTime(), req.location(), req.meetingLink(), req.interviewer());
        i.setStatus(InterviewStatus.SCHEDULED);
        i = interviews.save(i);

        if (app.getStatus() == ApplicationStatus.SHORTLISTED) {
            applicationService.applyTransition(app, ApplicationStatus.INTERVIEW_SCHEDULED, "Interview scheduled: " + i.getRoundName(), access.currentUser());
        }
        notifyBoth(i, NotificationType.INTERVIEW_SCHEDULED, "Interview scheduled", describe(i));
        audit.log("INTERVIEW_SCHEDULED", "Interview", i.getId(), describe(i));
        return InterviewDto.from(i);
    }

    @Transactional
    public InterviewDto reschedule(Long id, InterviewUpdateRequest req) {
        Interview i = find(id);
        requireAccess(i);
        if (!ACTIVE.contains(i.getStatus())) throw new ConflictException("Only scheduled interviews can be rescheduled");
        validateTimes(req.interviewDate(), req.startTime(), req.endTime());
        checkConflicts(i.getId(), i.getStudent().getId(), i.getCompany().getId(), req.interviewer(), req.interviewDate(), req.startTime(), req.endTime());
        fill(i, req.roundName(), req.interviewDate(), req.startTime(), req.endTime(), req.location(), req.meetingLink(), req.interviewer());
        i.setStatus(InterviewStatus.RESCHEDULED);
        i.setReminderSent(false);
        interviews.save(i);
        notifyBoth(i, NotificationType.INTERVIEW_RESCHEDULED, "Interview rescheduled", describe(i));
        audit.log("INTERVIEW_RESCHEDULED", "Interview", id, describe(i));
        return InterviewDto.from(i);
    }

    @Transactional
    public InterviewDto cancel(Long id, CancelRequest req) {
        Interview i = find(id);
        requireAccess(i);
        if (!ACTIVE.contains(i.getStatus())) throw new ConflictException("Only scheduled interviews can be cancelled");
        i.setStatus(InterviewStatus.CANCELLED);
        i.setFeedback(req == null || req.reason() == null || req.reason().isBlank() ? null : req.reason().trim());
        interviews.save(i);
        JobApplication app = i.getApplication();
        if (app != null && app.getStatus() == ApplicationStatus.INTERVIEW_SCHEDULED
                && interviews.findByApplicationIdAndStatusIn(app.getId(), ACTIVE).isEmpty()) {
            applicationService.applyTransition(app, ApplicationStatus.SHORTLISTED, "Interview cancelled", access.currentUser());
        }
        notifyBoth(i, NotificationType.INTERVIEW_CANCELLED, "Interview cancelled",
                describe(i) + (i.getFeedback() == null ? "" : " Reason: " + i.getFeedback()));
        audit.log("INTERVIEW_CANCELLED", "Interview", id, i.getFeedback());
        return InterviewDto.from(i);
    }

    @Transactional
    public InterviewDto recordResult(Long id, ResultRequest req) {
        Interview i = find(id);
        requireAccess(i);
        if (i.getStatus() == InterviewStatus.CANCELLED) throw new ConflictException("A cancelled interview cannot have a result");
        i.setResult(req.result());
        i.setFeedback(req.feedback() == null || req.feedback().isBlank() ? null : req.feedback().trim());
        i.setStatus(InterviewStatus.COMPLETED);
        interviews.save(i);
        notifications.send(i.getStudent().getUser(), NotificationType.APPLICATION_STATUS, "Interview completed",
                "Your " + i.getRoundName() + " round for " + i.getCompany().getName() + " has been marked completed. Check your applications for updates.",
                "/student/applications");
        audit.log("INTERVIEW_RESULT", "Interview", id, req.result().name());
        return InterviewDto.from(i);
    }

    // ------------------------------------------------------------------ queries
    @Transactional(readOnly = true)
    public List<InterviewDto> mine() {
        StudentProfile sp = access.currentStudent();
        return interviews.findAll((root, q, cb) -> cb.equal(root.get("student").get("id"), sp.getId()),
                org.springframework.data.domain.Sort.by("interviewDate", "startTime")).stream().map(InterviewDto::from).toList();
    }

    @Transactional(readOnly = true)
    public InterviewDto get(Long id) {
        Interview i = find(id);
        if (access.isStudent()) {
            if (!i.getStudent().getUser().getId().equals(access.currentUser().getId())) throw new ForbiddenException("Not your interview");
        } else {
            requireAccess(i);
        }
        return InterviewDto.from(i);
    }

    @Transactional(readOnly = true)
    public PageResponse<InterviewDto> search(LocalDate from, LocalDate to, InterviewStatus status, String q, Pageable pageable) {
        return PageResponse.of(interviews.findAll(spec(from, to, status, q), pageable), InterviewDto::from);
    }

    /** Calendar feed: every interview in the range visible to the caller (students: their own). */
    @Transactional(readOnly = true)
    public List<InterviewDto> calendar(LocalDate from, LocalDate to) {
        if (access.isStudent()) {
            Long sid = access.currentStudent().getId();
            return interviews.findAll((root, query, cb) -> cb.and(cb.equal(root.get("student").get("id"), sid),
                    cb.between(root.get("interviewDate"), from, to)), org.springframework.data.domain.Sort.by("interviewDate", "startTime"))
                    .stream().map(InterviewDto::from).toList();
        }
        return interviews.findAll(spec(from, to, null, null), org.springframework.data.domain.Sort.by("interviewDate", "startTime"))
                .stream().map(InterviewDto::from).toList();
    }

    // ------------------------------------------------------------------ scheduler hook
    @Transactional
    public int sendReminders() {
        int hours = Math.max(1, settings.getInt(SettingsService.INTERVIEW_HOURS));
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime limit = now.plusHours(hours);
        int sent = 0;
        for (Interview i : interviews.findByInterviewDateBetweenAndStatusInAndReminderSentFalse(now.toLocalDate(), limit.toLocalDate(), ACTIVE)) {
            LocalDateTime start = LocalDateTime.of(i.getInterviewDate(), i.getStartTime());
            if (start.isBefore(now) || start.isAfter(limit)) continue;
            notifyBoth(i, NotificationType.INTERVIEW_REMINDER, "Interview reminder", "Upcoming: " + describe(i));
            i.setReminderSent(true);
            interviews.save(i);
            sent++;
        }
        return sent;
    }

    // ------------------------------------------------------------------ helpers
    private Interview find(Long id) { return interviews.findById(id).orElseThrow(() -> new ResourceNotFoundException("Interview not found")); }

    private void requireAccess(Interview i) { access.requireCompanyAccess(i.getCompany()); }

    private void validateTimes(LocalDate date, LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) throw new BadRequestException("Interview end time must be after the start time");
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now())) throw new BadRequestException("Interview must be scheduled in the future");
        if (Duration.between(start, end).toHours() > 8) throw new BadRequestException("Interview duration cannot exceed 8 hours");
    }

    private void checkConflicts(Long selfId, Long studentId, Long companyId, String interviewer, LocalDate date, LocalTime start, LocalTime end) {
        for (Interview other : interviews.findByStudentIdAndInterviewDateAndStatusIn(studentId, date, ACTIVE)) {
            if (!Objects.equals(other.getId(), selfId) && overlaps(other, start, end)) {
                throw new ConflictException("The student already has an interview from " + other.getStartTime() + " to " + other.getEndTime() + " on that day");
            }
        }
        if (interviewer != null && !interviewer.isBlank()) {
            for (Interview other : interviews.findByCompanyIdAndInterviewerIgnoreCaseAndInterviewDateAndStatusIn(companyId, interviewer.trim(), date, ACTIVE)) {
                if (!Objects.equals(other.getId(), selfId) && overlaps(other, start, end)) {
                    throw new ConflictException("Interviewer " + interviewer.trim() + " is already booked from " + other.getStartTime() + " to " + other.getEndTime());
                }
            }
        }
    }

    private static boolean overlaps(Interview other, LocalTime start, LocalTime end) {
        return start.isBefore(other.getEndTime()) && other.getStartTime().isBefore(end);
    }

    private void fill(Interview i, String round, LocalDate date, LocalTime start, LocalTime end, String location, String link, String interviewer) {
        if ((location == null || location.isBlank()) && (link == null || link.isBlank())) {
            throw new BadRequestException("Provide an interview location or a meeting link");
        }
        i.setRoundName(round.trim());
        i.setInterviewDate(date);
        i.setStartTime(start);
        i.setEndTime(end);
        i.setLocation(location == null || location.isBlank() ? null : location.trim());
        i.setMeetingLink(link == null || link.isBlank() ? null : link.trim());
        i.setInterviewer(interviewer == null || interviewer.isBlank() ? null : interviewer.trim());
    }

    private String describe(Interview i) {
        return i.getRoundName() + " with " + i.getCompany().getName() + (i.getJob() == null ? "" : " for " + i.getJob().getTitle())
                + " on " + i.getInterviewDate() + " " + i.getStartTime() + "-" + i.getEndTime()
                + (i.getMeetingLink() != null ? " (" + i.getMeetingLink() + ")" : i.getLocation() != null ? " at " + i.getLocation() : "") + ".";
    }

    private void notifyBoth(Interview i, NotificationType type, String title, String message) {
        notifications.send(i.getStudent().getUser(), type, title, message, "/student/interviews");
        Set<Long> sent = new HashSet<>();
        if (i.getJob() != null && sent.add(i.getJob().getPostedBy().getId())) {
            notifications.send(i.getJob().getPostedBy(), type, title, i.getStudent().getUser().getFullName() + ": " + message, "/recruiter/interviews");
        }
        for (RecruiterProfile r : recruiters.findByCompanyId(i.getCompany().getId())) {
            if (sent.add(r.getUser().getId())) {
                notifications.send(r.getUser(), type, title, i.getStudent().getUser().getFullName() + ": " + message, "/recruiter/interviews");
            }
        }
    }

    private Specification<Interview> spec(LocalDate from, LocalDate to, InterviewStatus status, String q) {
        Long scope = access.isStaff() ? null : access.recruiterCompanyIdOrNull();
        boolean blocked = !access.isStaff() && scope == null;
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (blocked) return cb.disjunction();
            if (scope != null) ps.add(cb.equal(root.get("company").get("id"), scope));
            if (from != null) ps.add(cb.greaterThanOrEqualTo(root.get("interviewDate"), from));
            if (to != null) ps.add(cb.lessThanOrEqualTo(root.get("interviewDate"), to));
            if (status != null) ps.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.get("student").get("user").get("fullName")), like),
                        cb.like(cb.lower(root.get("roundName")), like), cb.like(cb.lower(root.get("company").get("name")), like)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
