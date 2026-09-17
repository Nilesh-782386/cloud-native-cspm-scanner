package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.entity.WorkloadSecuritySnapshotEntity;
import com.nilesh.cspm_scanner.model.WorkloadPostureTimeline;
import com.nilesh.cspm_scanner.service.WorkloadSecuritySnapshotService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RestController
@RequestMapping("/api/workload-snapshots")
@Tag(name = "Workload security snapshots", description = "Historical workload security snapshots")
public class WorkloadSecuritySnapshotController {

    private final WorkloadSecuritySnapshotService service;

    public WorkloadSecuritySnapshotController(WorkloadSecuritySnapshotService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List workload security snapshots", description = "Returns workload security snapshots sorted newest first.")
    public List<WorkloadSecuritySnapshotEntity> getAllSnapshots() {
        return service.getAllSnapshots();
    }

    @GetMapping("/timeline")
    @Operation(summary = "Get workload security timeline", description = "Returns limited historical posture points for one workload, oldest first.")
    public WorkloadPostureTimeline getTimeline(
            @RequestParam String namespace,
            @RequestParam String workloadKey,
            @RequestParam(defaultValue = "12") int limit) {
        return service.getTimeline(namespace, workloadKey, limit);
    }
}