package com.nilesh.cspm_scanner.model;

public record WorkloadRiskPriority(
        String namespace,
        String workloadKey,
        int openFindingCount,
        int criticalCount,
        int highCount,
        int mediumCount,
        int lowCount,
        int priorityScore,
        int correlationBonus,
        String priorityLevel,
        String ruleIdsSummary,
        String topRecommendation
) {
}