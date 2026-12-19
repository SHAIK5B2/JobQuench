package com.jobquench.controller;

import com.jobquench.dto.ReportDtos.ReportResult;
import com.jobquench.exception.BadRequestException;
import com.jobquench.service.AuditService;
import com.jobquench.service.ExportService;
import com.jobquench.service.ReportService;
import com.jobquench.util.DownloadResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('PLACEMENT_OFFICER','ADMIN')")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService reports;
    private final ExportService exports;
    private final AuditService audit;

    @GetMapping
    public List<String> available() { return ReportService.KEYS; }

    @GetMapping("/{key}")
    public ReportResult report(@PathVariable String key, @RequestParam(required = false) Long departmentId,
                               @RequestParam(required = false) Long academicYearId, @RequestParam(required = false) Integer graduationYear,
                               @RequestParam(required = false) Long companyId,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reports.build(key, new ReportService.Filter(departmentId, academicYearId, graduationYear, companyId, from, to));
    }

    @GetMapping("/{key}/export")
    public ResponseEntity<byte[]> export(@PathVariable String key, @RequestParam String format, @RequestParam(required = false) Long departmentId,
                                         @RequestParam(required = false) Long academicYearId, @RequestParam(required = false) Integer graduationYear,
                                         @RequestParam(required = false) Long companyId,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        ReportResult r = reports.build(key, new ReportService.Filter(departmentId, academicYearId, graduationYear, companyId, from, to));
        String base = "jobquench-" + r.key() + "-" + LocalDate.now();
        audit.log("REPORT_EXPORTED", "Report", null, key + " as " + format);
        return switch (format.toLowerCase()) {
            case "csv" -> DownloadResponse.ofBytes(exports.csv(r), base + ".csv", "text/csv; charset=UTF-8");
            case "xlsx", "excel" -> DownloadResponse.ofBytes(exports.xlsx(r), base + ".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            case "pdf" -> DownloadResponse.ofBytes(exports.pdf(r), base + ".pdf", "application/pdf");
            default -> throw new BadRequestException("Unsupported format. Use csv, xlsx or pdf");
        };
    }
}
