package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.model.WorkloadRiskPriority;
import com.nilesh.cspm_scanner.service.WorkloadRiskPriorityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/workload-risk-priorities")
@Tag(name = "Workload risk priorities", description = "Current workload remediation priorities")
public class WorkloadRiskPriorityController {

    private final WorkloadRiskPriorityService service;

    public WorkloadRiskPriorityController(WorkloadRiskPriorityService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List workload risk priorities", description = "Groups open findings by workload and ranks them by remediation priority.")
    public List<WorkloadRiskPriority> getPriorities() {
        return service.getPriorities();
    }
}