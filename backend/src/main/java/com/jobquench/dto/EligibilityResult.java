package com.jobquench.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Transparent result of comparing one student profile with one job's requirements. */
public record EligibilityResult(Long jobId, String jobTitle, boolean eligible, int matchPercentage, List<String> reasons,
                                List<String> matchedSkills, List<String> missingSkills,
                                BigDecimal requiredCgpa, BigDecimal studentCgpa, boolean cgpaOk,
                                List<String> requiredDepartments, String studentDepartment, boolean departmentOk,
                                Integer requiredGraduationYear, Integer studentGraduationYear, boolean graduationYearOk,
                                Integer maxBacklogs, Integer studentBacklogs, boolean backlogOk,
                                Map<String, Double> weights, Map<String, Double> breakdown) {
}
