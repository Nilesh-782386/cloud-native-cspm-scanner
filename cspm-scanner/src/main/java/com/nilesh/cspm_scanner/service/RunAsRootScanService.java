package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.model.SecurityFinding;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodSpec;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RunAsRootScanService {

    private final KubernetesClient kubernetesClient;

    public RunAsRootScanService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public List<SecurityFinding> scan() {
        return kubernetesClient.pods()
                .inNamespace("default")
                .list()
                .getItems()
                .stream()
                .flatMap(pod -> pod.getSpec().getContainers().stream()
                        .filter(container -> isRootUser(pod, container))
                        .map(container -> toFinding(pod, container)))
                .toList();
    }

    private boolean isRootUser(Pod pod, Container container) {
        Long effectiveRunAsUser = resolveEffectiveRunAsUser(pod, container);
        return effectiveRunAsUser != null && effectiveRunAsUser == 0L;
    }

    private Long resolveEffectiveRunAsUser(Pod pod, Container container) {
        if (container.getSecurityContext() != null && container.getSecurityContext().getRunAsUser() != null) {
            return container.getSecurityContext().getRunAsUser();
        }

        PodSpec podSpec = pod.getSpec();
        if (podSpec != null && podSpec.getSecurityContext() != null && podSpec.getSecurityContext().getRunAsUser() != null) {
            return podSpec.getSecurityContext().getRunAsUser();
        }

        return null;
    }

    private SecurityFinding toFinding(Pod pod, Container container) {
        return new SecurityFinding(
                "K8S-PSC-003",
                "HIGH",
                pod.getMetadata().getNamespace(),
                pod.getMetadata().getName(),
                container.getName(),
                "Effective securityContext.runAsUser is 0 (root)",
                "Run the container as a non-root user and set runAsNonRoot to true.",
                WorkloadIdentity.from(pod)
        );
    }
}
