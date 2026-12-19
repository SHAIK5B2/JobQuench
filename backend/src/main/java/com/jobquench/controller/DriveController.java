package com.jobquench.controller;

import com.jobquench.dto.DriveDtos.*;
import com.jobquench.dto.MessageResponse;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.DriveType;
import com.jobquench.service.DriveService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/drives")
@RequiredArgsConstructor
public class DriveController {
    private static final Set<String> SORTS = Set.of("id", "driveDate", "name", "createdAt");
    private final DriveService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<DriveDto> create(@Valid @RequestBody DriveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping
    public PageResponse<DriveDto> list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                       @RequestParam(required = false) DriveType type, @RequestParam(required = false) String q,
                                       @RequestParam(required = false) Boolean upcomingOnly,
                                       @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                       @RequestParam(required = false) String sort) {
        return service.list(from, to, type, q, upcomingOnly, PageUtil.of(page, size, sort, "driveDate", Sort.Direction.ASC, SORTS));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<DriveDto> mine() { return service.myRegistered(); }

    @GetMapping("/{id}")
    public DriveDto get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public DriveDto update(@PathVariable Long id, @Valid @RequestBody DriveRequest request) { return service.update(id, request); }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public MessageResponse delete(@PathVariable Long id) {
        service.delete(id);
        return new MessageResponse("Placement drive deleted");
    }

    @PostMapping("/{id}/register")
    @PreAuthorize("hasRole('STUDENT')")
    public DriveDto register(@PathVariable Long id) { return service.register(id); }

    @DeleteMapping("/{id}/register")
    @PreAuthorize("hasRole('STUDENT')")
    public DriveDto unregister(@PathVariable Long id) { return service.unregister(id); }

    @GetMapping("/{id}/registrations")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public List<RegistrationDto> registrations(@PathVariable Long id) { return service.registrationsOf(id); }

    @PutMapping("/{id}/registrations/{studentId}/attendance")
    @PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
    public RegistrationDto attendance(@PathVariable Long id, @PathVariable Long studentId, @RequestBody AttendanceRequest request) {
        return service.markAttendance(id, studentId, request.attended());
    }
}
