package com.nilesh.cspm_scanner.model;

public record RemediationStep(
        int order,
        String namespace,
        String workloadKey,
        String priorityLevel,
        int openFindingCount,
        int estimatedScoreImprovement,
        int projectedClusterScoreAfterRemediation,
        String ruleIdsSummary,
        String topRecommendation,
        String note
) {
}