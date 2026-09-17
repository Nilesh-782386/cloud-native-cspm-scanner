package com.nilesh.cspm_scanner.model;

import java.util.List;

public record WorkloadPostureTimeline(
        String namespace,
        String workloadKey,
        List<WorkloadPosturePoint> points
) {
}