package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.model.SecurityFinding;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AllowPrivilegeEscalationScanService {

    private final KubernetesClient kubernetesClient;

    public AllowPrivilegeEscalationScanService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public List<SecurityFinding> scan() {
        return kubernetesClient.pods()
                .inNamespace("default")
                .list()
                .getItems()
                .stream()
                .flatMap(pod -> pod.getSpec().getContainers().stream()
                        .filter(this::isAllowPrivilegeEscalationEnabled)
                        .map(container -> toFinding(pod, container)))
                .toList();
    }

    private boolean isAllowPrivilegeEscalationEnabled(Container container) {
        return container.getSecurityContext() != null
                && Boolean.TRUE.equals(container.getSecurityContext().getAllowPrivilegeEscalation());
    }

    private SecurityFinding toFinding(Pod pod, Container container) {
        return new SecurityFinding(
                "K8S-PSC-002",
                "HIGH",
                pod.getMetadata().getNamespace(),
                pod.getMetadata().getName(),
                container.getName(),
                "securityContext.allowPrivilegeEscalation is true",
                "Set securityContext.allowPrivilegeEscalation to false.",
                WorkloadIdentity.from(pod)
        );
    }
}
