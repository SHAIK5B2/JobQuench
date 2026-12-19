package com.jobquench.service;

import com.jobquench.dto.ReportDtos.ReportResult;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class ExportService {

    public byte[] csv(ReportResult r) {
        StringBuilder sb = new StringBuilder("﻿");
        sb.append(line(r.columns().stream().map(c -> (Object) c).toList())).append("\r\n");
        for (List<Object> row : r.rows()) sb.append(line(row)).append("\r\n");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String line(List<Object> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(csvCell(cells.get(i)));
        }
        return sb.toString();
    }

    /** Quotes the value and neutralises spreadsheet formula injection (=, +, -, @ at the start of text). */
    private static String csvCell(Object v) {
        if (v == null) return "";
        String s = v instanceof BigDecimal bd ? bd.toPlainString() : String.valueOf(v);
        if (!(v instanceof Number) && !s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) s = "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }

    public byte[] xlsx(ReportResult r) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(safeSheetName(r.title()));
            CellStyle head = wb.createCellStyle();
            org.apache.poi.ss.usermodel.Font bold = wb.createFont();
            bold.setBold(true);
            head.setFont(bold);
            head.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
            head.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            int rowIdx = 0;
            Row title = sheet.createRow(rowIdx++);
            title.createCell(0).setCellValue(r.title());
            for (Map.Entry<String, Object> e : r.summary().entrySet()) {
                Row s = sheet.createRow(rowIdx++);
                s.createCell(0).setCellValue(e.getKey());
                setCell(s.createCell(1), e.getValue());
            }
            rowIdx++;
            Row h = sheet.createRow(rowIdx++);
            for (int i = 0; i < r.columns().size(); i++) {
                Cell c = h.createCell(i);
                c.setCellValue(r.columns().get(i));
                c.setCellStyle(head);
            }
            for (List<Object> row : r.rows()) {
                Row x = sheet.createRow(rowIdx++);
                for (int i = 0; i < row.size(); i++) setCell(x.createCell(i), row.get(i));
            }
            for (int i = 0; i < r.columns().size(); i++) sheet.autoSizeColumn(i);
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Could not build the Excel file", e);
        }
    }

    private static void setCell(Cell c, Object v) {
        if (v == null) c.setBlank();
        else if (v instanceof Number n) c.setCellValue(n.doubleValue());
        else c.setCellValue(String.valueOf(v)); // always written as text, so formulas are never evaluated
    }

    private static String safeSheetName(String s) { return s.replaceAll("[\\\\/?*\\[\\]:]", " ").substring(0, Math.min(s.length(), 30)); }

    public byte[] pdf(ReportResult r) {
        boolean wide = r.columns().size() > 6;
        Document doc = new Document(wide ? PageSize.A4.rotate() : PageSize.A4, 30, 30, 36, 36);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph(r.title(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, new Color(13, 71, 161))));
            doc.add(new Paragraph("Generated " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm")) + " - JobQuench",
                    FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY)));
            doc.add(Chunk.NEWLINE);
            com.lowagie.text.Font f = FontFactory.getFont(FontFactory.HELVETICA, 9);
            for (Map.Entry<String, Object> e : r.summary().entrySet()) doc.add(new Paragraph(e.getKey() + ": " + (e.getValue() == null ? "-" : e.getValue()), f));
            doc.add(Chunk.NEWLINE);
            PdfPTable t = new PdfPTable(r.columns().size());
            t.setWidthPercentage(100);
            com.lowagie.text.Font hf = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
            com.lowagie.text.Font bf = FontFactory.getFont(FontFactory.HELVETICA, 8);
            for (String c : r.columns()) {
                PdfPCell cell = new PdfPCell(new Phrase(c, hf));
                cell.setBackgroundColor(new Color(13, 71, 161));
                cell.setPadding(4);
                t.addCell(cell);
            }
            t.setHeaderRows(1);
            for (List<Object> row : r.rows()) {
                for (Object v : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(v == null ? "-" : v instanceof BigDecimal bd ? bd.toPlainString() : String.valueOf(v), bf));
                    cell.setPadding(3);
                    t.addCell(cell);
                }
            }
            if (r.rows().isEmpty()) {
                PdfPCell none = new PdfPCell(new Phrase("No records match the selected filters.", bf));
                none.setColspan(r.columns().size());
                none.setPadding(6);
                t.addCell(none);
            }
            doc.add(t);
            doc.close();
            return out.toByteArray();
        } catch (DocumentException e) {
            throw new IllegalStateException("Could not build the PDF", e);
        }
    }
}
