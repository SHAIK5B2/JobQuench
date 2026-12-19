package com.jobquench.controller;

import com.jobquench.dto.CommonDtos.*;
import com.jobquench.entity.enums.CompanyStatus;
import com.jobquench.repository.AcademicYearRepository;
import com.jobquench.repository.CompanyRepository;
import com.jobquench.repository.DepartmentRepository;
import com.jobquench.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/lookups")
@RequiredArgsConstructor
public class LookupController {
    private final DepartmentRepository departments;
    private final AcademicYearRepository academicYears;
    private final SkillRepository skills;
    private final CompanyRepository companies;

    @GetMapping("/departments")
    @Transactional(readOnly = true)
    public List<DepartmentDto> departments() {
        return departments.findByActiveTrueOrderByNameAsc().stream().map(DepartmentDto::from).toList();
    }

    @GetMapping("/academic-years")
    @Transactional(readOnly = true)
    public List<AcademicYearDto> academicYears() {
        return academicYears.findAllByOrderByStartYearDesc().stream().map(AcademicYearDto::from).toList();
    }

    @GetMapping("/skills")
    @Transactional(readOnly = true)
    public List<SkillDto> skills() {
        return skills.findAllByOrderByNameAsc().stream().map(SkillDto::from).toList();
    }

    @GetMapping("/companies")
    @Transactional(readOnly = true)
    public List<CompanyLite> companies() {
        return companies.findAll().stream().filter(c -> c.getStatus() == CompanyStatus.APPROVED)
                .sorted(Comparator.comparing(c -> c.getName().toLowerCase())).map(CompanyLite::from).toList();
    }
}
