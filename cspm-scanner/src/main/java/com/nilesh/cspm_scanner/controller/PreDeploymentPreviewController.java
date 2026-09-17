package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.model.PreDeploymentPreview;
import com.nilesh.cspm_scanner.model.PreDeploymentPreviewRequest;
import com.nilesh.cspm_scanner.service.PreDeploymentPreviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pre-deployment")
@Tag(name = "Pre-deployment preview", description = "Read-only security preview for Kubernetes manifests")
public class PreDeploymentPreviewController {

    private final PreDeploymentPreviewService service;

    public PreDeploymentPreviewController(PreDeploymentPreviewService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    @Operation(summary = "Preview manifest security", description = "Evaluates supported Kubernetes YAML without contacting the cluster or persisting findings.")
    public PreDeploymentPreview preview(@RequestBody PreDeploymentPreviewRequest request) {
        return service.preview(request == null ? null : request.manifest());
    }
}