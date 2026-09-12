package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.model.SecurityFinding;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class HostNetworkScanService {

    private final KubernetesClient kubernetesClient;

    public HostNetworkScanService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public List<SecurityFinding> scan() {
        return kubernetesClient.pods()
                .inNamespace("default")
                .list()
                .getItems()
                .stream()
                .filter(pod -> pod.getSpec() != null && Boolean.TRUE.equals(pod.getSpec().getHostNetwork()))
                .map(this::toFinding)
                .toList();
    }

    private SecurityFinding toFinding(Pod pod) {
        return new SecurityFinding(
                "K8S-PSC-004",
                "HIGH",
                pod.getMetadata().getNamespace(),
                pod.getMetadata().getName(),
                "<pod-level>",
                "spec.hostNetwork is true",
                "Disable hostNetwork unless the workload has a documented network requirement.",
                WorkloadIdentity.from(pod)
        );
    }
}
