package com.jobquench.service;

import com.jobquench.dto.EligibilityResult;
import com.jobquench.entity.Department;
import com.jobquench.entity.Job;
import com.jobquench.entity.Skill;
import com.jobquench.entity.StudentProfile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Rule-based, fully transparent matching engine (no machine learning). Hard eligibility rules decide whether a student
 * may apply; a weighted score (weights are configurable in System Configuration) ranks jobs for the student.
 */
@Service
public class EligibilityService {
    private final SettingsService settings;

    public EligibilityService(SettingsService settings) { this.settings = settings; }

    public EligibilityResult evaluate(StudentProfile s, Job j) {
        Map<String, Double> weights = new LinkedHashMap<>();
        weights.put("skills", settings.getDouble(SettingsService.W_SKILLS));
        weights.put("cgpa", settings.getDouble(SettingsService.W_CGPA));
        weights.put("department", settings.getDouble(SettingsService.W_DEPARTMENT));
        weights.put("graduationYear", settings.getDouble(SettingsService.W_GRAD_YEAR));
        weights.put("academic", settings.getDouble(SettingsService.W_ACADEMIC));
        weights.put("preference", settings.getDouble(SettingsService.W_PREFERENCE));

        List<String> reasons = new ArrayList<>();

        // ---- skills
        Set<String> studentSkills = s.getSkills().stream().map(x -> x.getSkill().getName().toLowerCase()).collect(Collectors.toSet());
        List<String> required = j.getRequiredSkills().stream().map(Skill::getName).sorted(String.CASE_INSENSITIVE_ORDER).toList();
        List<String> matched = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String r : required) (studentSkills.contains(r.toLowerCase()) ? matched : missing).add(r);
        double skillRatio = required.isEmpty() ? 1.0 : matched.size() / (double) required.size();

        // ---- CGPA
        BigDecimal minCgpa = j.getMinCgpa();
        BigDecimal cgpa = s.getCgpa();
        boolean cgpaOk = minCgpa == null || (cgpa != null && cgpa.compareTo(minCgpa) >= 0);
        double cgpaRatio = (minCgpa == null || minCgpa.signum() == 0) ? 1.0
                : cgpa == null ? 0.0 : Math.min(1.0, cgpa.doubleValue() / minCgpa.doubleValue());
        if (!cgpaOk) reasons.add("CGPA " + (cgpa == null ? "is not set" : cgpa) + " is below the required minimum of " + minCgpa);

        // ---- department
        Set<Department> departments = j.getEligibleDepartments();
        boolean deptOk = departments.isEmpty() || (s.getDepartment() != null
                && departments.stream().anyMatch(d -> d.getId().equals(s.getDepartment().getId())));
        List<String> requiredDepartments = departments.stream().map(Department::getCode).sorted().toList();
        if (!deptOk) {
            reasons.add("Department " + (s.getDepartment() == null ? "is not set" : s.getDepartment().getCode())
                    + " is not eligible (allowed: " + String.join(", ", requiredDepartments) + ")");
        }

        // ---- graduation year
        boolean yearOk = j.getGraduationYear() == null || j.getGraduationYear().equals(s.getGraduationYear());
        if (!yearOk) {
            reasons.add("Graduation year " + (s.getGraduationYear() == null ? "is not set" : s.getGraduationYear())
                    + " does not match the required " + j.getGraduationYear());
        }

        // ---- backlogs (academic eligibility)
        int backlogs = s.getBacklogCount() == null ? 0 : s.getBacklogCount();
        boolean backlogOk = j.getMaxBacklogs() == null || backlogs <= j.getMaxBacklogs();
        if (!backlogOk) reasons.add("Backlogs (" + backlogs + ") exceed the allowed maximum of " + j.getMaxBacklogs());

        // ---- placement-office eligibility flag
        boolean profileOk = s.isPlacementEligible();
        if (!profileOk) {
            reasons.add("The placement office has marked you ineligible for placements"
                    + (s.getEligibilityRemarks() == null ? "" : " (" + s.getEligibilityRemarks() + ")"));
        }

        // ---- job preferences
        int prefChecks = 0;
        int prefHits = 0;
        if (s.getPreferredLocation() != null && !s.getPreferredLocation().isBlank()) {
            prefChecks++;
            if (j.getLocation() != null && j.getLocation().toLowerCase().contains(s.getPreferredLocation().trim().toLowerCase())) prefHits++;
        }
        if (s.getPreferredEmploymentType() != null) {
            prefChecks++;
            if (s.getPreferredEmploymentType() == j.getEmploymentType()) prefHits++;
        }
        double prefRatio = prefChecks == 0 ? 1.0 : prefHits / (double) prefChecks;

        Map<String, Double> breakdown = new LinkedHashMap<>();
        breakdown.put("skills", round(weights.get("skills") * skillRatio));
        breakdown.put("cgpa", round(weights.get("cgpa") * cgpaRatio));
        breakdown.put("department", deptOk ? weights.get("department") : 0.0);
        breakdown.put("graduationYear", yearOk ? weights.get("graduationYear") : 0.0);
        breakdown.put("academic", backlogOk ? weights.get("academic") : 0.0);
        breakdown.put("preference", round(weights.get("preference") * prefRatio));

        double total = weights.values().stream().mapToDouble(Double::doubleValue).sum();
        double earned = breakdown.values().stream().mapToDouble(Double::doubleValue).sum();
        int percentage = total <= 0 ? 0 : (int) Math.round(earned / total * 100.0);

        boolean eligible = cgpaOk && deptOk && yearOk && backlogOk && profileOk;
        if (eligible && !missing.isEmpty()) {
            reasons.add("Eligible to apply. Missing skills: " + String.join(", ", missing));
        } else if (eligible) {
            reasons.add("You meet all the requirements for this job");
        }

        return new EligibilityResult(j.getId(), j.getTitle(), eligible, percentage, reasons, matched, missing,
                minCgpa, cgpa, cgpaOk, requiredDepartments, s.getDepartment() == null ? null : s.getDepartment().getCode(), deptOk,
                j.getGraduationYear(), s.getGraduationYear(), yearOk, j.getMaxBacklogs(), backlogs, backlogOk, weights, breakdown);
    }

    private static double round(double v) { return Math.round(v * 100.0) / 100.0; }
}
