package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.model.RemediationPlan;
import com.nilesh.cspm_scanner.service.RemediationPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/remediation-plan")
@Tag(name = "Remediation impact plan", description = "Read-only estimated workload remediation impact")
public class RemediationPlanController {

    private final RemediationPlanService remediationPlanService;

    public RemediationPlanController(RemediationPlanService remediationPlanService) {
        this.remediationPlanService = remediationPlanService;
    }

    @GetMapping
    @Operation(summary = "Get remediation impact plan", description = "Returns ordered, estimated cluster score improvements for open workload findings.")
    public RemediationPlan getPlan() {
        return remediationPlanService.getPlan();
    }
}