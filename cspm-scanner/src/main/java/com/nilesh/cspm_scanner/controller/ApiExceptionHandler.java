package com.nilesh.cspm_scanner.controller;

import com.nilesh.cspm_scanner.service.PreDeploymentPreviewService.PreDeploymentPreviewException;
import io.fabric8.kubernetes.client.KubernetesClientException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(KubernetesClientException.class)
    public ResponseEntity<Map<String, String>> handleKubernetesClientException(KubernetesClientException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", "UNAVAILABLE",
                "message", "Kubernetes cluster is unavailable. Start Docker Desktop and verify kubectl get nodes."
        ));
    }

    @ExceptionHandler(PreDeploymentPreviewException.class)
    public ResponseEntity<Map<String, String>> handlePreDeploymentPreviewException(PreDeploymentPreviewException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "error", "PRE_DEPLOYMENT_PREVIEW_INVALID",
                "message", ex.getMessage()));
    }
}
