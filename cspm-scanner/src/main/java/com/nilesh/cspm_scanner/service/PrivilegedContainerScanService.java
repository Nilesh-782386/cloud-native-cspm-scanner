package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.model.SecurityFinding;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PrivilegedContainerScanService {

    private final KubernetesClient kubernetesClient;

    public PrivilegedContainerScanService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public List<SecurityFinding> scan() {
        return kubernetesClient.pods()
                .inNamespace("default")
                .list()
                .getItems()
                .stream()
                .flatMap(pod -> pod.getSpec().getContainers().stream()
                        .filter(this::isPrivileged)
                        .map(container -> toFinding(pod, container)))
                .toList();
    }

    private boolean isPrivileged(Container container) {
        return container.getSecurityContext() != null
                && Boolean.TRUE.equals(container.getSecurityContext().getPrivileged());
    }

    private SecurityFinding toFinding(Pod pod, Container container) {
        return new SecurityFinding(
                "K8S-PSC-001",
                "HIGH",
                pod.getMetadata().getNamespace(),
                pod.getMetadata().getName(),
                container.getName(),
                "securityContext.privileged is true",
                "Set securityContext.privileged to false or remove it.",
                WorkloadIdentity.from(pod)
        );
    }
}