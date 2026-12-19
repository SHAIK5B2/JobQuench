package com.jobquench.config;

import com.jobquench.entity.*;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.entity.enums.SkillCategory;
import com.jobquench.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Seeds only the reference data the system cannot run without: roles, an initial administrator (when none exists),
 * departments, the current academic year and a base skill catalogue. Everything is idempotent.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {
    private final RoleRepository roles;
    private final UserRepository users;
    private final DepartmentRepository departments;
    private final AcademicYearRepository academicYears;
    private final SkillRepository skills;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}") private String adminEmail;
    @Value("${app.admin.password}") private String adminPassword;
    @Value("${app.admin.name}") private String adminName;

    private static final String[][] DEPARTMENTS = {
            {"CSE", "Computer Science and Engineering"}, {"IT", "Information Technology"}, {"ECE", "Electronics and Communication Engineering"},
            {"EEE", "Electrical and Electronics Engineering"}, {"MECH", "Mechanical Engineering"}, {"CIVIL", "Civil Engineering"},
            {"AIDS", "Artificial Intelligence and Data Science"}, {"MBA", "Master of Business Administration"}, {"MCA", "Master of Computer Applications"}};

    private static final String[] TECH_SKILLS = {"Java", "Python", "C", "C++", "JavaScript", "TypeScript", "SQL", "React", "Node.js", "Spring Boot",
            "HTML", "CSS", "Git", "Docker", "AWS", "Data Structures", "Algorithms", "Machine Learning", "Data Analysis", "REST APIs", "MySQL",
            "MongoDB", "Linux", "Testing", "Embedded Systems", "CAD", "Networking"};
    private static final String[] SOFT_SKILLS = {"Communication", "Teamwork", "Problem Solving", "Leadership", "Time Management", "Aptitude"};

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (RoleName n : RoleName.values()) {
            if (roles.findByName(n).isEmpty()) roles.save(new Role(n));
        }
        if (users.countByRoles_Name(RoleName.ADMIN) == 0 && !users.existsByEmailIgnoreCase(adminEmail)) {
            User admin = new User();
            admin.setEmail(adminEmail.trim().toLowerCase());
            admin.setFullName(adminName);
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setStatus(AccountStatus.ACTIVE);
            admin.getRoles().add(roles.findByName(RoleName.ADMIN).orElseThrow());
            users.save(admin);
            log.warn("Created the initial administrator '{}'. Change its password after the first login.", admin.getEmail());
        }
        for (String[] d : DEPARTMENTS) {
            if (!departments.existsByCodeIgnoreCase(d[0])) {
                Department dep = new Department();
                dep.setCode(d[0]);
                dep.setName(d[1]);
                departments.save(dep);
            }
        }
        if (academicYears.count() == 0) {
            int y = LocalDate.now().getMonthValue() >= 6 ? LocalDate.now().getYear() : LocalDate.now().getYear() - 1;
            AcademicYear a = new AcademicYear();
            a.setLabel(y + "-" + (y + 1));
            a.setStartYear(y);
            a.setEndYear(y + 1);
            a.setCurrent(true);
            academicYears.save(a);
        }
        for (String s : TECH_SKILLS) ensureSkill(s, SkillCategory.TECHNICAL);
        for (String s : SOFT_SKILLS) ensureSkill(s, SkillCategory.SOFT);
    }

    private void ensureSkill(String name, SkillCategory c) {
        if (skills.findByNameIgnoreCase(name).isEmpty()) skills.save(new Skill(name, c));
    }
}
