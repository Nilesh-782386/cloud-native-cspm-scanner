package com.nilesh.cspm_scanner.model;

public record PreDeploymentFinding(
        String ruleId,
        String severity,
        String resourceName,
        String workloadKey,
        String namespace,
        String evidence,
        String recommendation
) {
}