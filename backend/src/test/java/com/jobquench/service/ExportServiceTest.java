package com.jobquench.service;

import com.jobquench.dto.ReportDtos.ReportResult;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ExportServiceTest {
    private final ExportService export = new ExportService();

    private ReportResult sample() {
        return new ReportResult("t", "Test", Map.of(), Map.of("rows", 2), List.of("Name", "Note"),
                List.of(Arrays.asList("Anita, S", "plain"), Arrays.asList("=HYPERLINK(\"x\")", null)));
    }

    @Test
    void csvQuotesCommasAndNeutralisesFormulas() {
        String csv = new String(export.csv(sample()), StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Anita, S\""));
        assertTrue(csv.contains("'=HYPERLINK"), "formula-like text must be prefixed so spreadsheets do not run it");
    }

    @Test
    void xlsxIsAZipFile() {
        byte[] data = export.xlsx(sample());
        assertEquals('P', data[0]);
        assertEquals('K', data[1]);
    }

    @Test
    void pdfStartsWithPdfHeader() {
        byte[] data = export.pdf(sample());
        assertEquals("%PDF", new String(data, 0, 4, StandardCharsets.US_ASCII));
    }
}
