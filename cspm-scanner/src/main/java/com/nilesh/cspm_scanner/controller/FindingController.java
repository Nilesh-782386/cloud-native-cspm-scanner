package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.service.FindingLifecycleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/findings")
@Tag(name = "Findings", description = "Current security findings and workload details")
public class FindingController {

    private final FindingLifecycleService findingLifecycleService;

    public FindingController(FindingLifecycleService findingLifecycleService) {
        this.findingLifecycleService = findingLifecycleService;
    }

    @GetMapping("/")
    @Operation(summary = "List active and resolved findings", description = "Returns the latest known findings sorted by most recently observed.")
    public List<SecurityFindingEntity> getAllFindings() {
        return findingLifecycleService.getAllFindings();
    }
}
