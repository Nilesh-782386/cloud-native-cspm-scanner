package com.nilesh.cspm_scanner.model;

import java.util.List;

public record RemediationPlan(
        int currentClusterScore,
        int projectedClusterScoreAfterAllRemediations,
        List<RemediationStep> steps
) {
}