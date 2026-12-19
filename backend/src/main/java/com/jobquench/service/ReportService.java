package com.jobquench.service;

import com.jobquench.dto.ReportDtos.ReportResult;
import com.jobquench.entity.*;
import com.jobquench.entity.enums.ApplicationStatus;
import com.jobquench.entity.enums.PlacementStatus;
import com.jobquench.exception.BadRequestException;
import com.jobquench.repository.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/** Builds reports by aggregating database records in Java; nothing is estimated or pre-filled. */
@Service
@RequiredArgsConstructor
public class ReportService {
    public static final List<String> KEYS = List.of("overview", "placements", "departments", "companies", "recruitment", "skills", "unplaced");

    private final StudentProfileRepository students;
    private final PlacementRecordRepository placements;
    private final JobApplicationRepository applications;
    private final JobRepository jobs;
    private final CompanyRepository companies;

    public record Filter(Long departmentId, Long academicYearId, Integer graduationYear, Long companyId, LocalDate from, LocalDate to) {
        Map<String, Object> asMap() {
            Map<String, Object> m = new LinkedHashMap<>();
            if (departmentId != null) m.put("departmentId", departmentId);
            if (academicYearId != null) m.put("academicYearId", academicYearId);
            if (graduationYear != null) m.put("graduationYear", graduationYear);
            if (companyId != null) m.put("companyId", companyId);
            if (from != null) m.put("from", from.toString());
            if (to != null) m.put("to", to.toString());
            return m;
        }
    }

    @Transactional(readOnly = true)
    public ReportResult build(String key, Filter f) {
        if (f.from() != null && f.to() != null && f.to().isBefore(f.from())) throw new BadRequestException("'to' date cannot be before 'from' date");
        Data d = load(f);
        return switch (key == null ? "" : key.toLowerCase()) {
            case "overview" -> overview(d, f);
            case "placements" -> placementsReport(d, f);
            case "departments" -> departments(d, f);
            case "companies" -> companiesReport(d, f);
            case "recruitment" -> recruitment(d, f);
            case "skills" -> skills(d, f);
            case "unplaced" -> unplaced(d, f);
            default -> throw new BadRequestException("Unknown report '" + key + "'. Available: " + String.join(", ", KEYS));
        };
    }

    // ------------------------------------------------------------------ data loading
    private record Data(List<StudentProfile> students, Set<Long> studentIds, List<PlacementRecord> placements,
                        List<JobApplication> applications, List<Job> jobs) {
        Set<Long> placedIds() {
            return placements.stream().filter(PlacementRecord::isPlaced).map(p -> p.getStudent().getId()).collect(Collectors.toSet());
        }
    }

    private Data load(Filter f) {
        Specification<StudentProfile> sspec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (f.departmentId() != null) ps.add(cb.equal(root.get("department").get("id"), f.departmentId()));
            if (f.academicYearId() != null) ps.add(cb.equal(root.get("academicYear").get("id"), f.academicYearId()));
            if (f.graduationYear() != null) ps.add(cb.equal(root.get("graduationYear"), f.graduationYear()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        List<StudentProfile> sts = students.findAll(sspec);
        Set<Long> ids = sts.stream().map(StudentProfile::getId).collect(Collectors.toSet());
        boolean studentFiltered = f.departmentId() != null || f.academicYearId() != null || f.graduationYear() != null;

        List<PlacementRecord> pls = placements.findAll().stream()
                .filter(p -> !studentFiltered || ids.contains(p.getStudent().getId()))
                .filter(p -> f.companyId() == null || p.getCompany().getId().equals(f.companyId()))
                .filter(p -> p.getOfferDate() == null || ((f.from() == null || !p.getOfferDate().isBefore(f.from())) && (f.to() == null || !p.getOfferDate().isAfter(f.to()))))
                .toList();
        List<JobApplication> apps = applications.findAll().stream()
                .filter(a -> !studentFiltered || ids.contains(a.getStudent().getId()))
                .filter(a -> f.companyId() == null || a.getJob().getCompany().getId().equals(f.companyId()))
                .filter(a -> a.getAppliedAt() == null || ((f.from() == null || !a.getAppliedAt().toLocalDate().isBefore(f.from())) && (f.to() == null || !a.getAppliedAt().toLocalDate().isAfter(f.to()))))
                .toList();
        List<Job> js = jobs.findAll().stream()
                .filter(j -> f.companyId() == null || j.getCompany().getId().equals(f.companyId()))
                .filter(j -> (f.from() == null || !j.getCreatedAt().toLocalDate().isBefore(f.from())) && (f.to() == null || !j.getCreatedAt().toLocalDate().isAfter(f.to())))
                .toList();
        return new Data(sts, ids, pls, apps, js);
    }

    // ------------------------------------------------------------------ reports
    private ReportResult overview(Data d, Filter f) {
        Set<Long> placedIds = d.placedIds();
        long total = d.students().size();
        long placed = d.students().stream().filter(s -> placedIds.contains(s.getId())).count();
        List<BigDecimal> pk = packages(d.placements().stream().filter(PlacementRecord::isPlaced).toList());
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalStudents", total);
        summary.put("placedStudents", placed);
        summary.put("unplacedStudents", total - placed);
        summary.put("placementPercentage", pct(placed, total));
        summary.put("averagePackage", avg(pk));
        summary.put("highestPackage", pk.stream().max(Comparator.naturalOrder()).orElse(null));
        summary.put("lowestPackage", pk.stream().min(Comparator.naturalOrder()).orElse(null));
        summary.put("recruitingCompanies", d.placements().stream().map(p -> p.getCompany().getId()).distinct().count());
        summary.put("jobs", d.jobs().size());
        summary.put("applications", d.applications().size());
        summary.put("offers", d.placements().size());

        List<List<Object>> rows = new ArrayList<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            rows.add(List.of(s.name(), d.applications().stream().filter(a -> a.getStatus() == s).count()));
        }
        return new ReportResult("overview", "Placement Overview", f.asMap(), summary, List.of("Application status", "Applications"), rows);
    }

    private ReportResult placementsReport(Data d, Filter f) {
        List<List<Object>> rows = new ArrayList<>();
        for (PlacementRecord p : d.placements().stream().sorted(Comparator.comparing(BaseEntity::getId).reversed()).toList()) {
            StudentProfile s = p.getStudent();
            rows.add(Arrays.asList(s.getRegistrationNumber(), s.getUser().getFullName(), s.getDepartment() == null ? null : s.getDepartment().getName(),
                    s.getGraduationYear(), p.getCompany().getName(), p.getJobRole(), p.getSalaryPackage(), p.getStatus().name(),
                    p.getOfferDate() == null ? null : p.getOfferDate().toString(), p.getJoiningDate() == null ? null : p.getJoiningDate().toString()));
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("records", rows.size());
        summary.put("placed", d.placements().stream().filter(PlacementRecord::isPlaced).count());
        return new ReportResult("placements", "Placement Records", f.asMap(), summary,
                List.of("Reg. No", "Student", "Department", "Grad. Year", "Company", "Role", "Package (LPA)", "Status", "Offer Date", "Joining Date"), rows);
    }

    private ReportResult departments(Data d, Filter f) {
        Set<Long> placedIds = d.placedIds();
        Map<String, List<StudentProfile>> byDept = new TreeMap<>();
        for (StudentProfile s : d.students()) byDept.computeIfAbsent(s.getDepartment() == null ? "Unassigned" : s.getDepartment().getName(), k -> new ArrayList<>()).add(s);
        List<List<Object>> rows = new ArrayList<>();
        for (var e : byDept.entrySet()) {
            Set<Long> ids = e.getValue().stream().map(StudentProfile::getId).collect(Collectors.toSet());
            long placed = e.getValue().stream().filter(s -> placedIds.contains(s.getId())).count();
            List<BigDecimal> pk = packages(d.placements().stream().filter(p -> p.isPlaced() && ids.contains(p.getStudent().getId())).toList());
            rows.add(Arrays.asList(e.getKey(), e.getValue().size(), placed, e.getValue().size() - placed, pct(placed, e.getValue().size()),
                    avg(pk), pk.stream().max(Comparator.naturalOrder()).orElse(null)));
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("departments", rows.size());
        return new ReportResult("departments", "Department-wise Placement", f.asMap(), summary,
                List.of("Department", "Students", "Placed", "Unplaced", "Placement %", "Avg Package (LPA)", "Highest Package (LPA)"), rows);
    }

    private ReportResult companiesReport(Data d, Filter f) {
        Map<Long, Company> cs = new LinkedHashMap<>();
        companies.findAll().stream().filter(c -> f.companyId() == null || c.getId().equals(f.companyId())).forEach(c -> cs.put(c.getId(), c));
        List<List<Object>> rows = new ArrayList<>();
        for (Company c : cs.values()) {
            long jobCount = d.jobs().stream().filter(j -> j.getCompany().getId().equals(c.getId())).count();
            long apps = d.applications().stream().filter(a -> a.getJob().getCompany().getId().equals(c.getId())).count();
            List<PlacementRecord> pls = d.placements().stream().filter(p -> p.getCompany().getId().equals(c.getId())).toList();
            List<PlacementRecord> hired = pls.stream().filter(PlacementRecord::isPlaced).toList();
            if (jobCount == 0 && apps == 0 && pls.isEmpty()) continue;
            List<BigDecimal> pk = packages(hired);
            rows.add(Arrays.asList(c.getName(), c.getStatus().name(), jobCount, apps, pls.size(), hired.size(), avg(pk), pk.stream().max(Comparator.naturalOrder()).orElse(null)));
        }
        rows.sort((a, b) -> Long.compare((Long) b.get(5), (Long) a.get(5)));
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("companies", rows.size());
        return new ReportResult("companies", "Company-wise Recruitment", f.asMap(), summary,
                List.of("Company", "Status", "Jobs", "Applications", "Offers", "Hired", "Avg Package (LPA)", "Highest Package (LPA)"), rows);
    }

    private ReportResult recruitment(Data d, Filter f) {
        List<List<Object>> rows = new ArrayList<>();
        for (Job j : d.jobs()) {
            List<JobApplication> as = d.applications().stream().filter(a -> a.getJob().getId().equals(j.getId())).toList();
            long shortlisted = as.stream().filter(a -> EnumSet.of(ApplicationStatus.SHORTLISTED, ApplicationStatus.INTERVIEW_SCHEDULED, ApplicationStatus.SELECTED,
                    ApplicationStatus.OFFERED, ApplicationStatus.ACCEPTED, ApplicationStatus.DECLINED).contains(a.getStatus())).count();
            long selected = as.stream().filter(a -> EnumSet.of(ApplicationStatus.SELECTED, ApplicationStatus.OFFERED, ApplicationStatus.ACCEPTED, ApplicationStatus.DECLINED).contains(a.getStatus())).count();
            long accepted = as.stream().filter(a -> a.getStatus() == ApplicationStatus.ACCEPTED).count();
            rows.add(Arrays.asList(j.getTitle(), j.getCompany().getName(), j.getStatus().name(), j.getVacancies(), as.size(), shortlisted, selected, accepted,
                    pct(accepted, as.size())));
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        long total = d.applications().size();
        summary.put("applications", total);
        summary.put("shortlisted", d.applications().stream().filter(a -> a.getStatus() != ApplicationStatus.APPLIED && a.getStatus() != ApplicationStatus.UNDER_REVIEW
                && a.getStatus() != ApplicationStatus.REJECTED && a.getStatus() != ApplicationStatus.WITHDRAWN).count());
        summary.put("accepted", d.applications().stream().filter(a -> a.getStatus() == ApplicationStatus.ACCEPTED).count());
        summary.put("rejected", d.applications().stream().filter(a -> a.getStatus() == ApplicationStatus.REJECTED).count());
        return new ReportResult("recruitment", "Recruitment Funnel by Job", f.asMap(), summary,
                List.of("Job", "Company", "Status", "Vacancies", "Applications", "Shortlisted+", "Selected+", "Accepted", "Conversion %"), rows);
    }

    private ReportResult skills(Data d, Filter f) {
        Map<String, long[]> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER); // [demand, supply]
        for (Job j : d.jobs()) for (Skill s : j.getRequiredSkills()) counts.computeIfAbsent(s.getName(), k -> new long[2])[0]++;
        for (StudentProfile sp : d.students()) for (StudentSkill ss : sp.getSkills()) counts.computeIfAbsent(ss.getSkill().getName(), k -> new long[2])[1]++;
        List<List<Object>> rows = new ArrayList<>();
        counts.forEach((name, c) -> rows.add(List.of(name, c[0], c[1], c[0] - c[1])));
        rows.sort((a, b) -> Long.compare((Long) b.get(3), (Long) a.get(3)));
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("skillsTracked", rows.size());
        summary.put("skillsInShortage", rows.stream().filter(r -> (Long) r.get(3) > 0).count());
        return new ReportResult("skills", "Skill Demand vs Student Supply", f.asMap(), summary,
                List.of("Skill", "Jobs requiring it", "Students having it", "Gap (demand - supply)"), rows);
    }

    private ReportResult unplaced(Data d, Filter f) {
        Set<Long> placedIds = d.placedIds();
        Map<Long, Long> appCount = d.applications().stream().collect(Collectors.groupingBy(a -> a.getStudent().getId(), Collectors.counting()));
        List<List<Object>> rows = new ArrayList<>();
        for (StudentProfile s : d.students()) {
            if (placedIds.contains(s.getId())) continue;
            rows.add(Arrays.asList(s.getRegistrationNumber(), s.getUser().getFullName(), s.getUser().getEmail(),
                    s.getDepartment() == null ? null : s.getDepartment().getName(), s.getGraduationYear(), s.getCgpa(), s.getBacklogCount(),
                    s.getProfileCompletion(), appCount.getOrDefault(s.getId(), 0L)));
        }
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("unplacedStudents", rows.size());
        return new ReportResult("unplaced", "Unplaced Students", f.asMap(), summary,
                List.of("Reg. No", "Student", "Email", "Department", "Grad. Year", "CGPA", "Backlogs", "Profile %", "Applications"), rows);
    }

    // ------------------------------------------------------------------ helpers
    private static List<BigDecimal> packages(List<PlacementRecord> recs) {
        return recs.stream().map(PlacementRecord::getSalaryPackage).filter(Objects::nonNull).toList();
    }

    private static BigDecimal avg(List<BigDecimal> v) {
        if (v.isEmpty()) return null;
        return v.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(v.size()), 2, RoundingMode.HALF_UP);
    }

    private static double pct(long part, long whole) {
        return whole == 0 ? 0.0 : Math.round(part * 1000.0 / whole) / 10.0;
    }
}
