package com.jobquench.dto;

import com.jobquench.entity.*;
import com.jobquench.entity.enums.SkillCategory;

public final class CommonDtos {
    private CommonDtos() { }

    public record DepartmentDto(Long id, String code, String name, boolean active) {
        public static DepartmentDto from(Department d) { return new DepartmentDto(d.getId(), d.getCode(), d.getName(), d.isActive()); }
    }

    public record AcademicYearDto(Long id, String label, int startYear, int endYear, boolean current) {
        public static AcademicYearDto from(AcademicYear a) {
            return new AcademicYearDto(a.getId(), a.getLabel(), a.getStartYear(), a.getEndYear(), a.isCurrent());
        }
    }

    public record SkillDto(Long id, String name, SkillCategory category) {
        public static SkillDto from(Skill s) { return new SkillDto(s.getId(), s.getName(), s.getCategory()); }
    }

    public record CompanyLite(Long id, String name) {
        public static CompanyLite from(Company c) { return new CompanyLite(c.getId(), c.getName()); }
    }
}
