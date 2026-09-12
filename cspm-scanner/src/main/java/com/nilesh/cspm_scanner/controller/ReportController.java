package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.service.FindingCsvReportService;
import com.nilesh.cspm_scanner.service.FindingPdfReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "CSV/PDF reports", description = "Download report exports for current findings")
public class ReportController {

    private final FindingCsvReportService findingCsvReportService;
    private final FindingPdfReportService findingPdfReportService;

    public ReportController(FindingCsvReportService findingCsvReportService, FindingPdfReportService findingPdfReportService) {
        this.findingCsvReportService = findingCsvReportService;
        this.findingPdfReportService = findingPdfReportService;
    }

    @GetMapping("/findings.csv")
    @Operation(summary = "Export findings to CSV", description = "Downloads the current findings as a CSV report.")
    public ResponseEntity<String> exportFindingsCsv() {
        String csv = findingCsvReportService.generateFindingsCsv();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename("cspm-findings-report.csv").build());

        return ResponseEntity.ok()
            .headers(headers)
            .body(csv);
    }

    @GetMapping("/findings.pdf")
    @Operation(summary = "Export findings to PDF", description = "Downloads the current findings as a PDF security report.")
    public ResponseEntity<byte[]> exportFindingsPdf() {
        byte[] pdfBytes = findingPdfReportService.generatePdf();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename("cspm-security-report.pdf").build());

        return ResponseEntity.ok()
            .headers(headers)
            .body(pdfBytes);
    }
}
