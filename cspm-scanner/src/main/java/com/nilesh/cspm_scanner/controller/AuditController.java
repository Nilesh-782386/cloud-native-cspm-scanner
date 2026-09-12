package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.entity.FindingEventEntity;
import com.nilesh.cspm_scanner.repository.FindingEventRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
@Tag(name = "Audit events", description = "Lifecycle events for findings")
public class AuditController {

    private final FindingEventRepository findingEventRepository;

    public AuditController(FindingEventRepository findingEventRepository) {
        this.findingEventRepository = findingEventRepository;
    }

    @GetMapping("/events")
    @Operation(summary = "Get recent audit events", description = "Returns the latest lifecycle audit events for all findings.")
    public List<FindingEventEntity> getRecentEvents() {
        return findingEventRepository.findTop20ByOrderByOccurredAtDesc();
    }
}
