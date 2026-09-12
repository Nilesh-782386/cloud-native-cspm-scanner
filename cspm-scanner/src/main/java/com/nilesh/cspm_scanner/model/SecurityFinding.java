package com.nilesh.cspm_scanner.model;

public record SecurityFinding(
        String ruleId,
        String severity,
        String namespace,
        String podName,
        String containerName,
        String evidence,
        String recommendation,
        String workloadKey
) {
}