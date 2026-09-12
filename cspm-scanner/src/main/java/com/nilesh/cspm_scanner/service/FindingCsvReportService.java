package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class FindingCsvReportService {

    private final SecurityFindingRepository securityFindingRepository;

    public FindingCsvReportService(SecurityFindingRepository securityFindingRepository) {
        this.securityFindingRepository = securityFindingRepository;
    }

    public String generateFindingsCsv() {
        List<SecurityFindingEntity> findings = securityFindingRepository.findByOrderByLastObservedAtDesc();
        StringBuilder csv = new StringBuilder();

        csv.append("ID,Rule ID,Severity,Namespace,Workload Key,Pod Name,Container,Status,First Detected,Last Observed,Resolved At,Evidence,Recommendation\n");

        for (SecurityFindingEntity finding : findings) {
            csv.append(csvEscape(finding.getId()))
                .append(',')
                .append(csvEscape(finding.getRuleId()))
                .append(',')
                .append(csvEscape(finding.getSeverity()))
                .append(',')
                .append(csvEscape(finding.getNamespace()))
                .append(',')
                .append(csvEscape(finding.getWorkloadKey()))
                .append(',')
                .append(csvEscape(finding.getPodName()))
                .append(',')
                .append(csvEscape(finding.getContainerName()))
                .append(',')
                .append(csvEscape(finding.getStatus()))
                .append(',')
                .append(csvEscape(formatInstant(finding.getFirstDetectedAt())))
                .append(',')
                .append(csvEscape(formatInstant(finding.getLastObservedAt())))
                .append(',')
                .append(csvEscape(formatInstant(finding.getResolvedAt())))
                .append(',')
                .append(csvEscape(finding.getEvidence()))
                .append(',')
                .append(csvEscape(finding.getRecommendation()))
                .append('\n');
        }

        return csv.toString();
    }

    private String formatInstant(Instant instant) {
        return instant == null ? "" : instant.toString();
    }

    private String csvEscape(Object value) {
        String text = value == null ? "" : value.toString();

        if (text.contains(",") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            text = text.replace("\"", "\"\"");
            return "\"" + text + "\"";
        }

        return text;
    }
}
