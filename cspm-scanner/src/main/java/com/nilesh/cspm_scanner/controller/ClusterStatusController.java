package com.nilesh.cspm_scanner.controller;

import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClientException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/cluster")
@Tag(name = "Cluster status", description = "Kubernetes connectivity and cluster reachability checks")
public class ClusterStatusController {

    private final KubernetesClient kubernetesClient;

    public ClusterStatusController(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @GetMapping("/status")
    @Operation(summary = "Check cluster connectivity", description = "Returns whether the local Kubernetes cluster is reachable and healthy from the scanner.")
    public ResponseEntity<Map<String, String>> getClusterStatus() {
        try {
            kubernetesClient.nodes().list();
            return ResponseEntity.ok(Map.of(
                    "status", "CONNECTED",
                    "message", "Local Kubernetes cluster is reachable"
            ));
        } catch (KubernetesClientException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                    "status", "UNAVAILABLE",
                    "message", "Local Kubernetes cluster is unavailable. Start Docker Desktop and verify kind is running."
            ));
        }
    }
}
