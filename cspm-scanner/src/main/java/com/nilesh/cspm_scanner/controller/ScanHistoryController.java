package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.entity.ScanRunEntity;
import com.nilesh.cspm_scanner.repository.ScanRunRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/scans")
@Tag(name = "Scan execution and scan history", description = "Run cluster security scans and review historical scan results")
public class ScanHistoryController {

    private final ScanRunRepository scanRunRepository;

    public ScanHistoryController(ScanRunRepository scanRunRepository) {
        this.scanRunRepository = scanRunRepository;
    }

    @GetMapping("/history")
    @Operation(summary = "Get recent scan history", description = "Returns the latest scan runs with detection and resolution counts.")
    public List<ScanRunEntity> getScanHistory() {
        return scanRunRepository.findTop20ByOrderByStartedAtDesc();
    }
}