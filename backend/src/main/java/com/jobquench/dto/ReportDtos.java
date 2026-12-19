package com.jobquench.dto;

import java.util.List;
import java.util.Map;

public final class ReportDtos {
    private ReportDtos() { }

    /** A tabular report plus headline figures. Every value is computed from database records at request time. */
    public record ReportResult(String key, String title, Map<String, Object> filters, Map<String, Object> summary,
                               List<String> columns, List<List<Object>> rows) {
    }
}
