package com.jobquench.controller;

import com.jobquench.dto.AdminDtos.*;
import com.jobquench.dto.CommonDtos.AcademicYearDto;
import com.jobquench.dto.CommonDtos.DepartmentDto;
import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.AccountStatus;
import com.jobquench.entity.enums.RoleName;
import com.jobquench.service.AdminService;
import com.jobquench.service.BackupService;
import com.jobquench.util.DownloadResponse;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService service;
    private final BackupService backups;
    private final com.jobquench.service.EmailService email;

    @GetMapping("/email/status")
    public java.util.Map<String, Object> emailStatus() {
        return java.util.Map.of("enabled", email.isEnabled(), "host", email.getSmtpHost(), "from", email.getFrom());
    }

    public record TestEmailRequest(@jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Email String to) { }

    @PostMapping("/email/test")
    public java.util.Map<String, String> testEmail(@jakarta.validation.Valid @RequestBody TestEmailRequest request) {
        try {
            email.sendTest(request.to().trim());
        } catch (Exception e) {
            throw new com.jobquench.exception.BadRequestException("Could not send the test e-mail: " + e.getMessage());
        }
        return java.util.Map.of("message", "Test e-mail sent to " + request.to().trim());
    }

    @GetMapping("/stats")
    public SystemStats stats() { return service.stats(); }

    // users
    @GetMapping("/users")
    public PageResponse<AdminUserDto> users(@RequestParam(required = false) String q, @RequestParam(required = false) RoleName role,
                                            @RequestParam(required = false) AccountStatus status, @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int size, @RequestParam(required = false) String sort) {
        return service.listUsers(q, role, status, PageUtil.of(page, size, sort, Set.of("id", "email", "fullName", "status", "createdAt", "lastLoginAt")));
    }

    @GetMapping("/users/{id}")
    public AdminUserDto user(@PathVariable Long id) { return service.getUser(id); }

    @PostMapping("/users")
    public ResponseEntity<AdminUserDto> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createUser(request));
    }

    @PutMapping("/users/{id}")
    public AdminUserDto updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) { return service.updateUser(id, request); }

    @PutMapping("/users/{id}/status")
    public AdminUserDto status(@PathVariable Long id, @Valid @RequestBody StatusRequest request) { return service.setStatus(id, request.status()); }

    @PutMapping("/users/{id}/roles")
    public AdminUserDto roles(@PathVariable Long id, @Valid @RequestBody RolesRequest request) { return service.setRoles(id, request.roles()); }

    @PostMapping("/users/{id}/reset-password")
    public MessageResponse resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordByAdminRequest request) {
        service.resetPassword(id, request.newPassword());
        return new MessageResponse("Password updated");
    }

    @DeleteMapping("/users/{id}")
    public AdminUserDto deactivate(@PathVariable Long id) { return service.deactivate(id); }

    // departments
    @GetMapping("/departments")
    public List<DepartmentDto> departments() { return service.listDepartments(); }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentDto> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    public DepartmentDto updateDepartment(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) { return service.updateDepartment(id, request); }

    @DeleteMapping("/departments/{id}")
    public MessageResponse deleteDepartment(@PathVariable Long id) {
        service.deleteDepartment(id);
        return new MessageResponse("Department removed");
    }

    // academic years
    @GetMapping("/academic-years")
    public List<AcademicYearDto> academicYears() { return service.listAcademicYears(); }

    @PostMapping("/academic-years")
    public ResponseEntity<AcademicYearDto> createYear(@Valid @RequestBody AcademicYearRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createAcademicYear(request));
    }

    @PutMapping("/academic-years/{id}")
    public AcademicYearDto updateYear(@PathVariable Long id, @Valid @RequestBody AcademicYearRequest request) { return service.updateAcademicYear(id, request); }

    @DeleteMapping("/academic-years/{id}")
    public MessageResponse deleteYear(@PathVariable Long id) {
        service.deleteAcademicYear(id);
        return new MessageResponse("Academic year removed");
    }

    // settings
    @GetMapping("/settings")
    public Map<String, String> settings() { return service.getSettings(); }

    @PutMapping("/settings")
    public Map<String, String> updateSettings(@Valid @RequestBody SettingsRequest request) { return service.updateSettings(request.values()); }

    // audit
    @GetMapping("/audit-logs")
    public PageResponse<AuditLogDto> audit(@RequestParam(required = false) String action, @RequestParam(required = false) String user,
                                           @RequestParam(required = false) String entityType,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                           @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.auditLogs(action, user, entityType, from, to, PageUtil.of(page, size, "createdAt,desc", Set.of("createdAt", "action", "userEmail")));
    }

    // backups
    @GetMapping("/backups")
    public List<BackupInfo> listBackups() { return backups.list(); }

    @PostMapping("/backups")
    public ResponseEntity<BackupInfo> createBackup() { return ResponseEntity.status(HttpStatus.CREATED).body(backups.create()); }

    @GetMapping("/backups/{name}/download")
    public ResponseEntity<Resource> downloadBackup(@PathVariable String name) { return DownloadResponse.of(backups.download(name), false); }

    @PostMapping("/backups/restore")
    public MessageResponse restore(@Valid @RequestBody RestoreRequest request) {
        if (!"RESTORE".equals(request.confirm())) throw new com.jobquench.exception.BadRequestException("Type RESTORE to confirm");
        backups.restore(request.name());
        return new MessageResponse("Database restored from " + request.name());
    }

    @DeleteMapping("/backups/{name}")
    public MessageResponse deleteBackup(@PathVariable String name) {
        backups.delete(name);
        return new MessageResponse("Backup deleted");
    }
}
