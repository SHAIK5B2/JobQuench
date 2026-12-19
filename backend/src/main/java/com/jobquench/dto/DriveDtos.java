package com.jobquench.dto;

import com.jobquench.entity.DriveRegistration;
import com.jobquench.entity.PlacementDrive;
import com.jobquench.entity.enums.DriveType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class DriveDtos {
    private DriveDtos() { }

    public record DriveRequest(@NotBlank @Size(max = 150) String name, Long companyId, @Size(max = 120) String jobRole,
                               @NotNull DriveType driveType, @NotNull LocalDate driveDate, @NotNull LocalTime startTime,
                               LocalTime endTime, @Size(max = 200) String venue,
                               @DecimalMin("0.0") @DecimalMax("10.0") BigDecimal minCgpa, @Min(0) @Max(50) Integer maxBacklogs,
                               @Min(2000) @Max(2100) Integer graduationYear, @Size(max = 500) String eligibilityNotes,
                               LocalDateTime registrationDeadline, @Size(max = 4000) String description) {
    }

    public record DriveDto(Long id, String name, Long companyId, String companyName, String jobRole, DriveType driveType,
                           LocalDate driveDate, LocalTime startTime, LocalTime endTime, String venue, BigDecimal minCgpa,
                           Integer maxBacklogs, Integer graduationYear, String eligibilityNotes, LocalDateTime registrationDeadline,
                           String description, long registrationCount, boolean registrationOpen, Boolean registered, Boolean eligible,
                           List<String> eligibilityReasons, LocalDateTime createdAt) {
        public static DriveDto from(PlacementDrive d, long registrations, boolean open, Boolean registered, Boolean eligible, List<String> reasons) {
            return new DriveDto(d.getId(), d.getName(), d.getCompany() == null ? null : d.getCompany().getId(),
                    d.getCompany() == null ? null : d.getCompany().getName(), d.getJobRole(), d.getDriveType(), d.getDriveDate(),
                    d.getStartTime(), d.getEndTime(), d.getVenue(), d.getMinCgpa(), d.getMaxBacklogs(), d.getGraduationYear(),
                    d.getEligibilityNotes(), d.getRegistrationDeadline(), d.getDescription(), registrations, open, registered, eligible,
                    reasons, d.getCreatedAt());
        }
    }

    public record AttendanceRequest(boolean attended) {
    }

    public record RegistrationDto(Long id, Long studentId, String studentName, String registrationNumber, String departmentName,
                                  BigDecimal cgpa, LocalDateTime registeredAt, boolean attended) {
        public static RegistrationDto from(DriveRegistration r) {
            var s = r.getStudent();
            return new RegistrationDto(r.getId(), s.getId(), s.getUser().getFullName(), s.getRegistrationNumber(),
                    s.getDepartment() == null ? null : s.getDepartment().getName(), s.getCgpa(), r.getCreatedAt(), r.isAttended());
        }
    }
}
