package com.nilesh.cspm_scanner.model;

import java.util.List;

public record PreDeploymentPreview(
        int plannedSecurityScore,
        int totalFindings,
        int criticalCount,
        int highCount,
        int mediumCount,
        int lowCount,
        List<PreDeploymentFinding> findings
) {
}