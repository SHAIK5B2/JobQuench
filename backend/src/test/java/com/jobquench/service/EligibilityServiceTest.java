package com.jobquench.service;

import com.jobquench.dto.EligibilityResult;
import com.jobquench.entity.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class EligibilityServiceTest {
    @Mock SettingsService settings;
    EligibilityService service;
    Department cse;

    @BeforeEach
    void setUp() {
        lenient().when(settings.getDouble(anyString())).thenAnswer(inv -> switch ((String) inv.getArgument(0)) {
            case SettingsService.W_SKILLS -> 40.0;
            case SettingsService.W_CGPA -> 20.0;
            case SettingsService.W_DEPARTMENT -> 15.0;
            case SettingsService.W_GRAD_YEAR -> 15.0;
            case SettingsService.W_ACADEMIC -> 10.0;
            default -> 0.0;
        });
        service = new EligibilityService(settings);
        cse = new Department();
        cse.setId(1L);
        cse.setCode("CSE");
        cse.setName("Computer Science");
    }

    private Skill skill(String name) {
        Skill s = new Skill();
        s.setName(name);
        return s;
    }

    private StudentProfile student(double cgpa, int backlogs, String... skills) {
        StudentProfile sp = new StudentProfile();
        sp.setDepartment(cse);
        sp.setCgpa(BigDecimal.valueOf(cgpa));
        sp.setBacklogCount(backlogs);
        sp.setGraduationYear(2026);
        sp.setPlacementEligible(true);
        for (String n : skills) {
            StudentSkill ss = new StudentSkill();
            ss.setStudent(sp);
            ss.setSkill(skill(n));
            sp.getSkills().add(ss);
        }
        return sp;
    }

    private Job job(double minCgpa, int maxBacklogs, String... skills) {
        Job j = new Job();
        j.setId(10L);
        j.setTitle("Engineer");
        j.setMinCgpa(BigDecimal.valueOf(minCgpa));
        j.setMaxBacklogs(maxBacklogs);
        j.setGraduationYear(2026);
        j.getEligibleDepartments().add(cse);
        for (String n : skills) j.getRequiredSkills().add(skill(n));
        return j;
    }

    @Test
    void fullMatchIsEligibleWith100Percent() {
        EligibilityResult r = service.evaluate(student(8.0, 0, "Java", "SQL"), job(7.0, 1, "Java", "SQL"));
        assertTrue(r.eligible());
        assertEquals(100, r.matchPercentage());
        assertTrue(r.missingSkills().isEmpty());
    }

    @Test
    void missingSkillsReducePercentageButDoNotBlockApplying() {
        EligibilityResult r = service.evaluate(student(8.0, 0, "Java"), job(7.0, 1, "Java", "SQL"));
        assertTrue(r.eligible());
        assertTrue(r.matchPercentage() < 100);
        assertEquals(java.util.List.of("SQL"), r.missingSkills());
    }

    @Test
    void lowCgpaMakesStudentIneligibleWithAReason() {
        EligibilityResult r = service.evaluate(student(6.0, 0, "Java"), job(7.0, 1, "Java"));
        assertFalse(r.eligible());
        assertFalse(r.cgpaOk());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("CGPA")));
    }

    @Test
    void tooManyBacklogsMakesStudentIneligible() {
        EligibilityResult r = service.evaluate(student(8.0, 3, "Java"), job(7.0, 1, "Java"));
        assertFalse(r.eligible());
        assertFalse(r.backlogOk());
    }

    @Test
    void wrongDepartmentMakesStudentIneligible() {
        StudentProfile s = student(8.0, 0, "Java");
        Department mech = new Department();
        mech.setId(2L);
        mech.setCode("MECH");
        s.setDepartment(mech);
        EligibilityResult r = service.evaluate(s, job(7.0, 1, "Java"));
        assertFalse(r.eligible());
        assertFalse(r.departmentOk());
    }

    @Test
    void placementOfficeCanMarkStudentIneligible() {
        StudentProfile s = student(9.0, 0, "Java");
        s.setPlacementEligible(false);
        s.setEligibilityRemarks("Disciplinary hold");
        EligibilityResult r = service.evaluate(s, job(7.0, 1, "Java"));
        assertFalse(r.eligible());
        assertTrue(r.reasons().stream().anyMatch(x -> x.contains("Disciplinary hold")));
    }

    @Test
    void skillMatchingIsCaseInsensitive() {
        EligibilityResult r = service.evaluate(student(8.0, 0, "java"), job(7.0, 1, "Java"));
        assertEquals(100, r.matchPercentage());
    }
}
