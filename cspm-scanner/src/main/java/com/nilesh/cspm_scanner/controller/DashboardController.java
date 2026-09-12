package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.model.DashboardSummary;
import com.nilesh.cspm_scanner.service.DashboardSummaryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@Tag(name = "Dashboard summary", description = "Security posture summary and score information")
public class DashboardController {

    private final DashboardSummaryService dashboardSummaryService;

    public DashboardController(DashboardSummaryService dashboardSummaryService) {
        this.dashboardSummaryService = dashboardSummaryService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Get dashboard summary", description = "Returns the current security score and finding totals for the cluster.")
    public DashboardSummary getSummary() {
        return dashboardSummaryService.getSummary();
    }
}
