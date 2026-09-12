package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.DashboardSummary;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class FindingPdfReportService {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault());

    private final SecurityFindingRepository securityFindingRepository;
    private final DashboardSummaryService dashboardSummaryService;

    public FindingPdfReportService(SecurityFindingRepository securityFindingRepository, DashboardSummaryService dashboardSummaryService) {
        this.securityFindingRepository = securityFindingRepository;
        this.dashboardSummaryService = dashboardSummaryService;
    }

    public byte[] generatePdf() {
        List<SecurityFindingEntity> findings = securityFindingRepository.findByOrderByLastObservedAtDesc();
        DashboardSummary summary = dashboardSummaryService.getSummary();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate());
            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 20, Font.BOLD);
            Font sectionFont = new Font(Font.HELVETICA, 12, Font.BOLD);
            Font normalFont = new Font(Font.HELVETICA, 9, Font.NORMAL);
            Font boldFont = new Font(Font.HELVETICA, 9, Font.BOLD);

            Paragraph title = new Paragraph("Cloud-Native Security Posture Report", titleFont);
            title.setSpacingAfter(12f);
            document.add(title);

            String generatedAt = FORMATTER.format(Instant.now());
            Paragraph meta = new Paragraph(
                "Generated: " + generatedAt + "\n"
                    + "Security Score: " + summary.securityScore() + "\n"
                    + "Open Findings: " + summary.openFindings() + "\n"
                    + "Resolved Findings: " + summary.resolvedFindings() + "\n"
                    + "Critical Open: " + summary.criticalOpen() + " | High Open: " + summary.highOpen() + " | Medium Open: " + summary.mediumOpen() + " | Low Open: " + summary.lowOpen(),
                normalFont
            );
            meta.setSpacingAfter(18f);
            document.add(meta);

            document.add(new Paragraph("Summary", sectionFont));
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(35f);
            summaryTable.setSpacingAfter(18f);

            addCell(summaryTable, "Security Score", boldFont, true);
            addCell(summaryTable, String.valueOf(summary.securityScore()), normalFont, false);
            addCell(summaryTable, "Open", boldFont, true);
            addCell(summaryTable, String.valueOf(summary.openFindings()), normalFont, false);
            addCell(summaryTable, "Resolved", boldFont, true);
            addCell(summaryTable, String.valueOf(summary.resolvedFindings()), normalFont, false);
            addCell(summaryTable, "Critical", boldFont, true);
            addCell(summaryTable, String.valueOf(summary.criticalOpen()), normalFont, false);
            addCell(summaryTable, "High", boldFont, true);
            addCell(summaryTable, String.valueOf(summary.highOpen()), normalFont, false);
            addCell(summaryTable, "Medium", boldFont, true);
            addCell(summaryTable, String.valueOf(summary.mediumOpen()), normalFont, false);
            addCell(summaryTable, "Low", boldFont, true);
            addCell(summaryTable, String.valueOf(summary.lowOpen()), normalFont, false);
            document.add(summaryTable);

            document.add(new Paragraph("Findings", sectionFont));

            for (int i = 0; i < findings.size(); i++) {
                SecurityFindingEntity finding = findings.get(i);
                PdfPTable findingTable = new PdfPTable(new float[] {1.6f, 4.4f});
                findingTable.setWidthPercentage(100f);
                findingTable.setSpacingAfter(12f);

                addCell(findingTable, "Rule ID", boldFont, true);
                addCell(findingTable, safeText(finding.getRuleId()), normalFont, false);
                addCell(findingTable, "Severity", boldFont, true);
                addCell(findingTable, safeText(finding.getSeverity()), normalFont, false);
                addCell(findingTable, "Namespace", boldFont, true);
                addCell(findingTable, safeText(finding.getNamespace()), normalFont, false);
                addCell(findingTable, "Workload Key", boldFont, true);
                addCell(findingTable, safeText(finding.getWorkloadKey()), normalFont, false);
                addCell(findingTable, "Status", boldFont, true);
                addCell(findingTable, safeText(finding.getStatus()), normalFont, false);
                addCell(findingTable, "Observed", boldFont, true);
                addCell(findingTable, safeText(formatInstant(finding.getLastObservedAt())), normalFont, false);
                addCell(findingTable, "Resolved At", boldFont, true);
                addCell(findingTable, safeText(formatInstant(finding.getResolvedAt())), normalFont, false);
                addCell(findingTable, "Evidence", boldFont, true);
                addCell(findingTable, safeText(finding.getEvidence()), normalFont, false);
                addCell(findingTable, "Recommendation", boldFont, true);
                addCell(findingTable, safeText(finding.getRecommendation()), normalFont, false);

                document.add(findingTable);

                if (i < findings.size() - 1) {
                    document.newPage();
                }
            }

            document.close();
            return outputStream.toByteArray();
        } catch (DocumentException | IOException e) {
            throw new IllegalStateException("Failed to generate PDF report", e);
        }
    }

    private void addCell(PdfPTable table, String value, Font font, boolean isHeader) {
        PdfPCell cell = new PdfPCell(new Phrase(value, font));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(6f);
        table.addCell(cell);
    }

    private String safeText(String text) {
        return text == null ? "N/A" : text;
    }

    private String formatInstant(Instant instant) {
        return instant == null ? "Not resolved" : FORMATTER.format(instant);
    }
}
