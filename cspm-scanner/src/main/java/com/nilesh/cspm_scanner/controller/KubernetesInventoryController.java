package com.nilesh.cspm_scanner.controller;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cluster")
public class KubernetesInventoryController {

    private final KubernetesClient kubernetesClient;

    public KubernetesInventoryController(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    @GetMapping("/pods")
    public List<PodSummary> listPods() {
        return kubernetesClient.pods()
                .inAnyNamespace()
                .list()
                .getItems()
                .stream()
                .map(this::toPodSummary)
                .toList();
    }

    private PodSummary toPodSummary(Pod pod) {
        String phase = pod.getStatus() != null && pod.getStatus().getPhase() != null
                ? pod.getStatus().getPhase()
                : "UNKNOWN";

        return new PodSummary(
                pod.getMetadata().getNamespace(),
                pod.getMetadata().getName(),
                phase
        );
    }

    public record PodSummary(
            String namespace,
            String name,
            String phase
    ) {
    }
}