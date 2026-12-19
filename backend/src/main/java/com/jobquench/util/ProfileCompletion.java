package com.jobquench.util;

import com.jobquench.entity.StudentProfile;

public final class ProfileCompletion {
    private ProfileCompletion() { }

    private static boolean has(String s) { return s != null && !s.isBlank(); }

    /** Percentage (0-100) of the 14 tracked profile items that are filled in. */
    public static int compute(StudentProfile p, boolean hasResume) {
        int total = 14;
        int filled = 0;
        if (p.getUser() != null && has(p.getUser().getFullName())) filled++;
        if (p.getUser() != null && has(p.getUser().getPhone())) filled++;
        if (has(p.getRegistrationNumber())) filled++;
        if (p.getDepartment() != null) filled++;
        if (has(p.getDegree())) filled++;
        if (p.getAcademicYear() != null) filled++;
        if (p.getGraduationYear() != null) filled++;
        if (p.getCgpa() != null) filled++;
        if (has(p.getLinkedinUrl()) || has(p.getGithubUrl()) || has(p.getPortfolioUrl())) filled++;
        if (!p.getSkills().isEmpty()) filled++;
        if (!p.getProjects().isEmpty()) filled++;
        if (!p.getCertifications().isEmpty()) filled++;
        if (!p.getExperiences().isEmpty()) filled++;
        if (hasResume) filled++;
        return (int) Math.round(filled * 100.0 / total);
    }
}
