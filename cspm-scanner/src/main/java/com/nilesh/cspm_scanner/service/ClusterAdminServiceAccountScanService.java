package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.model.SecurityFinding;
import io.fabric8.kubernetes.api.model.rbac.ClusterRoleBinding;
import io.fabric8.kubernetes.api.model.rbac.Subject;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClusterAdminServiceAccountScanService {

    private final KubernetesClient kubernetesClient;

    public ClusterAdminServiceAccountScanService(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public List<SecurityFinding> scan() {
        return kubernetesClient.rbac().clusterRoleBindings().list().getItems().stream()
                .filter(this::isClusterAdminBinding)
                .flatMap(binding -> binding.getSubjects().stream()
                        .filter(this::isServiceAccountSubject)
                        .map(subject -> toFinding(binding, subject)))
                .toList();
    }

    private boolean isClusterAdminBinding(ClusterRoleBinding binding) {
        if (binding.getRoleRef() == null) {
            return false;
        }
        return "ClusterRole".equalsIgnoreCase(binding.getRoleRef().getKind())
                && "cluster-admin".equals(binding.getRoleRef().getName());
    }

    private boolean isServiceAccountSubject(Subject subject) {
        return subject != null && "ServiceAccount".equalsIgnoreCase(subject.getKind());
    }

    private SecurityFinding toFinding(ClusterRoleBinding binding, Subject subject) {
        String namespace = subject.getNamespace() != null ? subject.getNamespace() : "cluster-wide";
        String serviceAccountName = subject.getName();

        return new SecurityFinding(
                "K8S-RBAC-001",
                "CRITICAL",
                namespace,
                binding.getMetadata().getName(),
                "<rbac-binding>",
                "ServiceAccount '" + serviceAccountName + "' is bound to ClusterRole 'cluster-admin' through ClusterRoleBinding '" + binding.getMetadata().getName() + "'",
                "Replace cluster-admin with a namespace-scoped Role or a least-privilege ClusterRole.",
                "serviceaccount:" + namespace + ":" + serviceAccountName
        );
    }
}
