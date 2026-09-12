package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.model.SecurityFinding;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MissingResourceLimitsScanService {

    private final KubernetesClient kubernetesClient;

    public MissingResourceLimitsScanService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public List<SecurityFinding> scan() {
        return kubernetesClient.pods()
                .inNamespace("default")
                .list()
                .getItems()
                .stream()
                .flatMap(pod -> pod.getSpec().getContainers().stream()
                        .filter(this::isMissingResourceLimits)
                        .map(container -> toFinding(pod, container)))
                .toList();
    }

    private boolean isMissingResourceLimits(Container container) {
        if (container.getResources() == null || container.getResources().getLimits() == null) {
            return true;
        }

        return !container.getResources().getLimits().containsKey("cpu")
                || !container.getResources().getLimits().containsKey("memory");
    }

    private SecurityFinding toFinding(Pod pod, Container container) {
        return new SecurityFinding(
                "K8S-RES-001",
                "MEDIUM",
                pod.getMetadata().getNamespace(),
                pod.getMetadata().getName(),
                container.getName(),
                "resources.limits.cpu or resources.limits.memory is not configured",
                "Configure CPU and memory limits to reduce resource-exhaustion risk.",
                WorkloadIdentity.from(pod)
        );
    }
}
