package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.entity.SecurityRegressionEventEntity;
import com.nilesh.cspm_scanner.repository.SecurityRegressionEventRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/security-regressions")
@Tag(name = "Security regressions", description = "Detected workload security regressions")
public class SecurityRegressionController {

    private final SecurityRegressionEventRepository repository;

    public SecurityRegressionController(SecurityRegressionEventRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    @Operation(summary = "List security regressions", description = "Returns security regression events sorted newest first.")
    public List<SecurityRegressionEventEntity> getAllRegressions() {
        return repository.findAllByOrderByDetectedAtDesc();
    }
}