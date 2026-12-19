package com.jobquench.service;

import com.jobquench.dto.JobDtos.JobDto;
import com.jobquench.entity.AlumniProfile;
import com.jobquench.entity.Company;
import com.jobquench.entity.StudentProfile;
import com.jobquench.entity.enums.*;
import com.jobquench.repository.*;
import com.jobquench.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/** Per-role dashboard figures. Every number is a live database count. */
@Service
@RequiredArgsConstructor
public class DashboardService {
    private static final List<InterviewStatus> UPCOMING = List.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED);

    private final AccessService access;
    private final JobApplicationRepository applications;
    private final JobRepository jobs;
    private final CompanyRepository companies;
    private final InterviewRepository interviews;
    private final PlacementDriveRepository drives;
    private final PlacementRecordRepository placements;
    private final DocumentRepository documents;
    private final CourseProgressRepository courseProgress;
    private final NotificationRepository notifications;
    private final MentorshipRequestRepository mentorship;
    private final AlumniOpportunityRepository opportunities;
    private final StudentProfileRepository students;
    private final CompanyReviewRepository reviews;
    private final JobService jobService;
    private final AdminService adminService;
    private final ReportService reportService;

    @Transactional(readOnly = true)
    public Map<String, Object> current() {
        Map<String, Object> out = new LinkedHashMap<>();
        Long userId = SecurityUtils.currentUserId();
        out.put("unreadNotifications", notifications.countByUserIdAndReadFalse(userId));
        out.put("announcement", null);
        if (access.isStudent()) out.put("student", student());
        else if (SecurityUtils.hasRole(RoleName.RECRUITER)) out.put("recruiter", recruiter());
        else if (SecurityUtils.hasRole(RoleName.ALUMNI)) out.put("alumni", alumni(userId));
        if (SecurityUtils.hasRole(RoleName.PLACEMENT_OFFICER) || SecurityUtils.hasRole(RoleName.ADMIN)) out.put("officer", officer());
        if (SecurityUtils.hasRole(RoleName.ADMIN)) out.put("admin", adminService.stats());
        return out;
    }

    private Map<String, Object> student() {
        StudentProfile sp = access.currentStudent();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("profileCompletion", sp.getProfileCompletion());
        m.put("placementEligible", sp.isPlacementEligible());
        m.put("placed", placements.existsByStudentIdAndStatusIn(sp.getId(), PlacementService.PLACED));
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) byStatus.put(s.name(), applications.countByStudentIdAndStatus(sp.getId(), s));
        m.put("applicationsByStatus", byStatus);
        m.put("totalApplications", applications.countByStudentId(sp.getId()));
        List<JobDto> rec = jobService.recommended(5);
        m.put("recommendedJobs", rec);
        m.put("coursesInProgress", courseProgress.countByStudentIdAndStatus(sp.getId(), CourseProgressStatus.IN_PROGRESS));
        m.put("coursesCompleted", courseProgress.countByStudentIdAndStatus(sp.getId(), CourseProgressStatus.COMPLETED));
        m.put("upcomingDrives", drives.countByDriveDateGreaterThanEqual(LocalDate.now()));
        m.put("pendingMentorshipRequests", mentorship.countByStudentIdAndStatus(SecurityUtils.currentUserId(), MentorshipStatus.PENDING));
        return m;
    }

    private Map<String, Object> recruiter() {
        Map<String, Object> m = new LinkedHashMap<>();
        Company c = access.currentRecruiter().getCompany();
        m.put("companyId", c == null ? null : c.getId());
        m.put("companyName", c == null ? null : c.getName());
        m.put("companyStatus", c == null ? null : c.getStatus());
        if (c == null) return m;
        Map<String, Long> jobsByStatus = new LinkedHashMap<>();
        for (JobStatus s : JobStatus.values()) jobsByStatus.put(s.name(), jobs.countByCompanyIdAndStatus(c.getId(), s));
        m.put("jobsByStatus", jobsByStatus);
        m.put("totalApplications", applications.countByJobCompanyId(c.getId()));
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) byStatus.put(s.name(), applications.countByJobCompanyIdAndStatus(c.getId(), s));
        m.put("applicationsByStatus", byStatus);
        m.put("upcomingInterviews", interviews.countByCompanyIdAndInterviewDateGreaterThanEqualAndStatusIn(c.getId(), LocalDate.now(), UPCOMING));
        m.put("offers", placements.countByCompanyId(c.getId()));
        m.put("hired", placements.countByCompanyIdAndStatusIn(c.getId(), PlacementService.PLACED));
        return m;
    }

    private Map<String, Object> alumni(Long userId) {
        Map<String, Object> m = new LinkedHashMap<>();
        AlumniProfile ap = access.currentAlumni();
        m.put("pendingMentorshipRequests", mentorship.countByAlumniUserIdAndStatus(userId, MentorshipStatus.PENDING));
        m.put("acceptedMentees", mentorship.countByAlumniUserIdAndStatus(userId, MentorshipStatus.ACCEPTED));
        m.put("opportunitiesPosted", ap == null ? 0 : opportunities.findByAlumniIdOrderByCreatedAtDesc(ap.getId()).size());
        return m;
    }

    private Map<String, Object> officer() {
        Map<String, Object> m = new LinkedHashMap<>();
        long total = students.count();
        long placed = placements.findStudentIdsByStatusIn(PlacementService.PLACED).size();
        m.put("totalStudents", total);
        m.put("placedStudents", placed);
        m.put("unplacedStudents", total - placed);
        m.put("placementPercentage", total == 0 ? 0.0 : Math.round(placed * 1000.0 / total) / 10.0);
        m.put("pendingJobApprovals", jobs.countByStatus(JobStatus.PENDING_APPROVAL));
        m.put("pendingCompanyApprovals", companies.countByStatus(CompanyStatus.PENDING));
        m.put("pendingDocuments", documents.countByVerificationStatus(VerificationStatus.PENDING));
        m.put("openJobs", jobs.countByStatus(JobStatus.OPEN));
        m.put("upcomingDrives", drives.countByDriveDateGreaterThanEqual(LocalDate.now()));
        m.put("upcomingInterviews", interviews.countByInterviewDateGreaterThanEqualAndStatusIn(LocalDate.now(), UPCOMING));
        m.put("flaggedReviews", reviews.countByFlaggedTrue());
        m.put("departmentStats", reportService.build("departments", new ReportService.Filter(null, null, null, null, null, null)).rows());
        return m;
    }
}
