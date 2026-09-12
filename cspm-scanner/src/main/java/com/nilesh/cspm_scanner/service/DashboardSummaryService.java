package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.DashboardSummary;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DashboardSummaryService {

    private final SecurityFindingRepository securityFindingRepository;

    public DashboardSummaryService(SecurityFindingRepository securityFindingRepository) {
        this.securityFindingRepository = securityFindingRepository;
    }

    public DashboardSummary getSummary() {
        List<SecurityFindingEntity> findings = securityFindingRepository.findAll();
        int openFindings = 0;
        int resolvedFindings = 0;
        int criticalOpen = 0;
        int highOpen = 0;
        int mediumOpen = 0;
        int lowOpen = 0;

        for (SecurityFindingEntity finding : findings) {
            if ("OPEN".equals(finding.getStatus())) {
                openFindings++;
                switch (finding.getSeverity()) {
                    case "CRITICAL" -> criticalOpen++;
                    case "HIGH" -> highOpen++;
                    case "MEDIUM" -> mediumOpen++;
                    case "LOW" -> lowOpen++;
                    default -> {
                    }
                }
            } else if ("RESOLVED".equals(finding.getStatus())) {
                resolvedFindings++;
            }
        }

        int securityScore = Math.max(0,
                100
                        - (criticalOpen * 25)
                        - (highOpen * 15)
                        - (mediumOpen * 8)
                        - (lowOpen * 3));

        return new DashboardSummary(
                securityScore,
                findings.size(),
                openFindings,
                resolvedFindings,
                criticalOpen,
                highOpen,
                mediumOpen,
                lowOpen);
    }
}
