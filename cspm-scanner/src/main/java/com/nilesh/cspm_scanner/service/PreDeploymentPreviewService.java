package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.model.PreDeploymentFinding;
import com.nilesh.cspm_scanner.model.PreDeploymentPreview;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.HasMetadata;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodSpec;
import io.fabric8.kubernetes.api.model.apps.Deployment;
import io.fabric8.kubernetes.api.model.rbac.ClusterRoleBinding;
import io.fabric8.kubernetes.api.model.rbac.Subject;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class PreDeploymentPreviewService {

    private static final int MAX_MANIFEST_BYTES = 128 * 1024;
    private static final Map<String, Integer> SEVERITY_DEDUCTIONS = Map.of(
            "CRITICAL", 25,
            "HIGH", 15,
            "MEDIUM", 8,
            "LOW", 3
    );
            private static final io.fabric8.kubernetes.client.utils.KubernetesSerialization SERIALIZATION =
                new io.fabric8.kubernetes.client.utils.KubernetesSerialization();
    public PreDeploymentPreview preview(String manifest) {
        validateManifest(manifest);
        List<Object> resources = parseResources(manifest);
        List<PreDeploymentFinding> findings = new ArrayList<>();
        for (Object resource : resources) {
            if (resource instanceof Pod pod) {
                evaluatePod(pod, findings);
            } else if (resource instanceof Deployment deployment) {
                evaluateDeployment(deployment, findings);
            } else if (resource instanceof ClusterRoleBinding binding) {
                evaluateClusterRoleBinding(binding, findings);
            }
        }

        int criticalCount = countBySeverity(findings, "CRITICAL");
        int highCount = countBySeverity(findings, "HIGH");
        int mediumCount = countBySeverity(findings, "MEDIUM");
        int lowCount = countBySeverity(findings, "LOW");
        int deductions = criticalCount * SEVERITY_DEDUCTIONS.get("CRITICAL")
            + highCount * SEVERITY_DEDUCTIONS.get("HIGH")
            + mediumCount * SEVERITY_DEDUCTIONS.get("MEDIUM")
            + lowCount * SEVERITY_DEDUCTIONS.get("LOW");
        return new PreDeploymentPreview(
                Math.max(0, 100 - deductions),
                findings.size(),
                criticalCount,
                highCount,
                mediumCount,
                lowCount,
                findings);
    }

    private void validateManifest(String manifest) {
        if (manifest == null || manifest.isBlank()) {
            throw new PreDeploymentPreviewException("manifest must not be blank");
        }
        if (manifest.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_MANIFEST_BYTES) {
            throw new PreDeploymentPreviewException("manifest must not exceed 128 KB");
        }
    }

    private List<Object> parseResources(String manifest) {
        try {
            List<Object> resources = new ArrayList<>();
                com.fasterxml.jackson.databind.MappingIterator<JsonNode> documents = new ObjectMapper(new YAMLFactory())
                    .readerFor(com.fasterxml.jackson.databind.JsonNode.class)
                    .readValues(manifest);
            while (documents.hasNext()) {
                var document = documents.next();
                if (document != null && !document.isNull()) {
                    resources.add(SERIALIZATION.unmarshal(document.toString()));
                }
            }
            if (resources.isEmpty()) {
                throw new PreDeploymentPreviewException("manifest contains no Kubernetes resources");
            }
            return resources;
        } catch (PreDeploymentPreviewException ex) {
            throw ex;
        } catch (java.io.IOException ex) {
            throw new PreDeploymentPreviewException("manifest is not valid Kubernetes YAML", ex);
        } catch (RuntimeException ex) {
            throw new PreDeploymentPreviewException("manifest is not valid Kubernetes YAML", ex);
        }
    }

    private void evaluateDeployment(Deployment deployment, List<PreDeploymentFinding> findings) {
        if (deployment.getSpec() != null && deployment.getSpec().getTemplate() != null) {
            Pod pod = new Pod();
            pod.setMetadata(deployment.getSpec().getTemplate().getMetadata());
            pod.setSpec(deployment.getSpec().getTemplate().getSpec());
            if (pod.getMetadata() == null) {
                pod.setMetadata(deployment.getMetadata());
            }
            evaluatePod(pod, findings);
        }
    }

    private void evaluatePod(Pod pod, List<PreDeploymentFinding> findings) {
        if (pod.getSpec() == null) {
            return;
        }
        String namespace = namespaceOf(pod);
        String workloadKey = workloadKeyOf(pod);
        PodSpec spec = pod.getSpec();

        if (Boolean.TRUE.equals(spec.getHostNetwork())) {
            findings.add(finding("K8S-PSC-004", "HIGH", "<pod-level>", workloadKey, namespace,
                    "spec.hostNetwork is true",
                    "Disable hostNetwork unless the workload has a documented network requirement."));
        }
        for (Container container : spec.getContainers() == null ? List.<Container>of() : spec.getContainers()) {
            String resourceName = container.getName();
            if (container.getSecurityContext() != null && Boolean.TRUE.equals(container.getSecurityContext().getPrivileged())) {
                findings.add(finding("K8S-PSC-001", "HIGH", resourceName, workloadKey, namespace,
                        "securityContext.privileged is true",
                        "Set securityContext.privileged to false or remove it."));
            }
            if (container.getSecurityContext() != null && Boolean.TRUE.equals(container.getSecurityContext().getAllowPrivilegeEscalation())) {
                findings.add(finding("K8S-PSC-002", "HIGH", resourceName, workloadKey, namespace,
                        "securityContext.allowPrivilegeEscalation is true",
                        "Set securityContext.allowPrivilegeEscalation to false."));
            }
            Long runAsUser = container.getSecurityContext() != null ? container.getSecurityContext().getRunAsUser() : null;
            if (runAsUser == null && spec.getSecurityContext() != null) {
                runAsUser = spec.getSecurityContext().getRunAsUser();
            }
            if (runAsUser != null && runAsUser == 0L) {
                findings.add(finding("K8S-PSC-003", "HIGH", resourceName, workloadKey, namespace,
                        "Effective securityContext.runAsUser is 0 (root)",
                        "Run the container as a non-root user and set runAsNonRoot to true."));
            }
            if (container.getResources() == null || container.getResources().getLimits() == null
                    || !container.getResources().getLimits().containsKey("cpu")
                    || !container.getResources().getLimits().containsKey("memory")) {
                findings.add(finding("K8S-RES-001", "MEDIUM", resourceName, workloadKey, namespace,
                        "resources.limits.cpu or resources.limits.memory is not configured",
                        "Configure CPU and memory limits to reduce resource-exhaustion risk."));
            }
        }
    }

    private void evaluateClusterRoleBinding(ClusterRoleBinding binding, List<PreDeploymentFinding> findings) {
        if (binding.getRoleRef() == null || !"ClusterRole".equalsIgnoreCase(binding.getRoleRef().getKind())
                || !"cluster-admin".equals(binding.getRoleRef().getName())) {
            return;
        }
        for (Subject subject : binding.getSubjects() == null ? List.<Subject>of() : binding.getSubjects()) {
            if (subject != null && "ServiceAccount".equalsIgnoreCase(subject.getKind())) {
                String namespace = subject.getNamespace() != null ? subject.getNamespace() : "cluster-wide";
                String name = subject.getName();
                findings.add(finding("K8S-RBAC-001", "CRITICAL", nameOf(binding),
                        "serviceaccount:" + namespace + ":" + name, namespace,
                        "ServiceAccount '" + name + "' is bound to ClusterRole 'cluster-admin' through ClusterRoleBinding '" + nameOf(binding) + "'",
                        "Replace cluster-admin with a namespace-scoped Role or a least-privilege ClusterRole."));
            }
        }
    }

    private PreDeploymentFinding finding(String ruleId, String severity, String resourceName,
                                         String workloadKey, String namespace, String evidence, String recommendation) {
        return new PreDeploymentFinding(ruleId, severity, resourceName, workloadKey, namespace, evidence, recommendation);
    }

    private String namespaceOf(HasMetadata resource) {
        return resource.getMetadata() != null && resource.getMetadata().getNamespace() != null
                ? resource.getMetadata().getNamespace() : "default";
    }

    private String nameOf(HasMetadata resource) {
        return resource.getMetadata() != null && resource.getMetadata().getName() != null
                ? resource.getMetadata().getName() : "Unknown";
    }

    private String workloadKeyOf(Pod pod) {
        if (pod.getMetadata() != null && pod.getMetadata().getLabels() != null) {
            if (pod.getMetadata().getLabels().containsKey("app.kubernetes.io/name")) {
                return pod.getMetadata().getLabels().get("app.kubernetes.io/name");
            }
            if (pod.getMetadata().getLabels().containsKey("app")) {
                return pod.getMetadata().getLabels().get("app");
            }
        }
        return nameOf(pod);
    }

    private int countBySeverity(List<PreDeploymentFinding> findings, String severity) {
        return (int) findings.stream().filter(finding -> severity.equals(finding.severity())).count();
    }

    public static class PreDeploymentPreviewException extends RuntimeException {
        public PreDeploymentPreviewException(String message) {
            super(message);
        }

        public PreDeploymentPreviewException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}