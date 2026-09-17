package com.nilesh.cspm_scanner.model;

import java.time.Instant;

public record WorkloadPosturePoint(
        Instant observedAt,
        int riskScore,
        int openFindingCount,
        int criticalCount,
        int highCount,
        int mediumCount,
        int lowCount,
        String ruleIdsSummary
) {
}