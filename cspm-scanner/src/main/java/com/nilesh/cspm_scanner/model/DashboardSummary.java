package com.nilesh.cspm_scanner.model;

public record DashboardSummary(
        int securityScore,
        int totalFindings,
        int openFindings,
        int resolvedFindings,
        int criticalOpen,
        int highOpen,
        int mediumOpen,
        int lowOpen
) {
}
