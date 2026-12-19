package com.jobquench.controller;

import com.jobquench.dto.InterviewDtos.*;
import com.jobquench.dto.PageResponse;
import com.jobquench.entity.enums.InterviewStatus;
import com.jobquench.service.InterviewService;
import com.jobquench.util.PageUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
public class InterviewController {
    private static final Set<String> SORTS = Set.of("id", "interviewDate", "startTime", "status", "createdAt");
    private final InterviewService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public ResponseEntity<InterviewDto> schedule(@Valid @RequestBody InterviewRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.schedule(request));
    }

    /** Calendar file of the student's scheduled interviews; opens in Google Calendar, Outlook and Apple Calendar. */
    @GetMapping(value = "/my.ics", produces = "text/calendar")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<String> myCalendar() {
        var fmt = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
        StringBuilder b = new StringBuilder("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//JobQuench//Interviews//EN\r\n");
        for (InterviewDto i : service.mine()) {
            if ((i.status() != InterviewStatus.SCHEDULED && i.status() != InterviewStatus.RESCHEDULED) || i.interviewDate() == null || i.startTime() == null) continue;
            var start = java.time.LocalDateTime.of(i.interviewDate(), i.startTime());
            var end = i.endTime() == null ? start.plusHours(1) : java.time.LocalDateTime.of(i.interviewDate(), i.endTime());
            String where = i.meetingLink() != null && !i.meetingLink().isBlank() ? i.meetingLink() : (i.location() == null ? "" : i.location());
            b.append("BEGIN:VEVENT\r\nUID:jobquench-interview-").append(i.id()).append("@jobquench\r\n")
                    .append("DTSTAMP:").append(java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).format(fmt)).append("Z\r\n")
                    .append("DTSTART:").append(start.format(fmt)).append("\r\nDTEND:").append(end.format(fmt)).append("\r\n")
                    .append("SUMMARY:").append(ics(i.companyName() + " interview" + (i.roundName() == null ? "" : " - " + i.roundName()))).append("\r\n")
                    .append("LOCATION:").append(ics(where)).append("\r\nEND:VEVENT\r\n");
        }
        b.append("END:VCALENDAR\r\n");
        return ResponseEntity.ok().header("Content-Disposition", "attachment; filename=\"jobquench-interviews.ics\"").body(b.toString());
    }

    private static String ics(String t) {
        return t == null ? "" : t.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n");
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public List<InterviewDto> mine() { return service.mine(); }

    @GetMapping("/calendar")
    public List<InterviewDto> calendar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.calendar(from, to);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public PageResponse<InterviewDto> search(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                             @RequestParam(required = false) InterviewStatus status, @RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(required = false) String sort) {
        return service.search(from, to, status, q,
                PageUtil.of(page, size, sort, "interviewDate", org.springframework.data.domain.Sort.Direction.DESC, SORTS));
    }

    @GetMapping("/{id}")
    public InterviewDto get(@PathVariable Long id) { return service.get(id); }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public InterviewDto reschedule(@PathVariable Long id, @Valid @RequestBody InterviewUpdateRequest request) {
        return service.reschedule(id, request);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public InterviewDto cancel(@PathVariable Long id, @RequestBody(required = false) @Valid CancelRequest request) {
        return service.cancel(id, request);
    }

    @PostMapping("/{id}/result")
    @PreAuthorize("hasAnyRole('RECRUITER','PLACEMENT_OFFICER','ADMIN')")
    public InterviewDto result(@PathVariable Long id, @Valid @RequestBody ResultRequest request) {
        return service.recordResult(id, request);
    }
}
