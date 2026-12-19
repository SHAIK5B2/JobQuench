package com.jobquench.service;

import com.jobquench.entity.*;
import com.jobquench.entity.enums.JobStatus;
import com.jobquench.entity.enums.PlacementStatus;
import com.jobquench.repository.JobRepository;
import com.jobquench.repository.PlacementRecordRepository;
import com.jobquench.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/** Read-only summaries: placement analytics for officers and a skill-gap report for students. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InsightsService {
    private final PlacementRecordRepository placements;
    private final StudentProfileRepository students;
    private final JobRepository jobs;
    private final AccessService access;

    private static BigDecimal avg(List<BigDecimal> xs) {
        if (xs.isEmpty()) return null;
        return xs.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(xs.size()), 2, RoundingMode.HALF_UP);
    }

    private static List<Map<String, Object>> rows(Map<String, Long> counts, int limit) {
        return counts.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(limit).map(e -> Map.<String, Object>of("name", e.getKey(), "count", e.getValue())).toList();
    }

    public Map<String, Object> analytics() {
        List<PlacementRecord> all = placements.findAll();
        List<PlacementRecord> placed = all.stream().filter(PlacementRecord::isPlaced).toList();
        long totalStudents = students.count();
        Set<Long> placedStudents = placed.stream().map(p -> p.getStudent().getId()).collect(Collectors.toSet());
        List<BigDecimal> packages = placed.stream().map(PlacementRecord::getSalaryPackage).filter(Objects::nonNull).toList();

        Map<String, Long> byCompany = placed.stream().collect(Collectors.groupingBy(p -> p.getCompany().getName(), Collectors.counting()));
        Map<String, Long> byYear = placed.stream().filter(p -> p.getOfferDate() != null)
                .collect(Collectors.groupingBy(p -> String.valueOf(p.getOfferDate().getYear()), TreeMap::new, Collectors.counting()));

        Map<String, Long> studentsByDept = students.findAll().stream().filter(s -> s.getDepartment() != null)
                .collect(Collectors.groupingBy(s -> s.getDepartment().getName(), Collectors.counting()));
        Map<String, Long> placedByDept = placed.stream().map(PlacementRecord::getStudent).distinct().filter(s -> s.getDepartment() != null)
                .collect(Collectors.groupingBy(s -> s.getDepartment().getName(), Collectors.counting()));
        List<Map<String, Object>> departments = studentsByDept.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(e -> {
            long p = placedByDept.getOrDefault(e.getKey(), 0L);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", e.getKey()); m.put("students", e.getValue()); m.put("placed", p);
            m.put("ratePercent", e.getValue() == 0 ? 0 : Math.round(p * 1000.0 / e.getValue()) / 10.0);
            return m;
        }).toList();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalStudents", totalStudents);
        out.put("placedStudents", placedStudents.size());
        out.put("placementRatePercent", totalStudents == 0 ? 0 : Math.round(placedStudents.size() * 1000.0 / totalStudents) / 10.0);
        out.put("offers", all.stream().filter(p -> p.getStatus() != PlacementStatus.DECLINED).count());
        out.put("averagePackage", avg(packages));
        out.put("highestPackage", packages.stream().max(Comparator.naturalOrder()).orElse(null));
        out.put("departments", departments);
        out.put("topCompanies", rows(byCompany, 8));
        out.put("placedByYear", byYear.entrySet().stream().map(e -> Map.<String, Object>of("name", e.getKey(), "count", e.getValue())).toList());
        return out;
    }

    /** Skills required by open jobs that the student does not have yet, most demanded first. */
    public Map<String, Object> skillGap() {
        StudentProfile me = access.currentStudent();
        Set<String> have = me.getSkills().stream().map(s -> s.getSkill().getName().toLowerCase()).collect(Collectors.toSet());
        List<Job> open = jobs.findAll().stream().filter(j -> j.getStatus() == JobStatus.OPEN).toList();
        Map<String, Long> missing = new HashMap<>();
        int fullyCovered = 0;
        for (Job j : open) {
            boolean gap = false;
            for (Skill s : j.getRequiredSkills()) {
                if (!have.contains(s.getName().toLowerCase())) { missing.merge(s.getName(), 1L, Long::sum); gap = true; }
            }
            if (!gap && !j.getRequiredSkills().isEmpty()) fullyCovered++;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("openJobs", open.size());
        out.put("jobsFullyCoveredBySkills", fullyCovered);
        out.put("yourSkills", me.getSkills().size());
        out.put("missingSkills", rows(missing, 10).stream().map(m -> Map.of("skill", m.get("name"), "jobsRequiring", m.get("count"))).toList());
        return out;
    }
}
