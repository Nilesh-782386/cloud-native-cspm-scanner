package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.service.FindingLifecycleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/scans")
@Tag(name = "Scan execution and scan history", description = "Run cluster security scans and review historical scan results")
public class SecurityScanController {

    private final FindingLifecycleService findingLifecycleService;

    public SecurityScanController(FindingLifecycleService findingLifecycleService) {
        this.findingLifecycleService = findingLifecycleService;
    }

    @PostMapping("/privileged-containers")
    @Operation(summary = "Run privileged container scan", description = "Triggers the CSPM scan and returns the latest findings for privileged container checks.")
    public List<SecurityFindingEntity> scanPrivilegedContainers() {
        return findingLifecycleService.runPrivilegedContainerScan();
    }

    @PostMapping("/run")
    @Operation(summary = "Run full scan", description = "Executes the full local Kubernetes security scan and returns the updated finding set.")
    public List<SecurityFindingEntity> runFullScan() {
        return findingLifecycleService.runPrivilegedContainerScan();
    }
}