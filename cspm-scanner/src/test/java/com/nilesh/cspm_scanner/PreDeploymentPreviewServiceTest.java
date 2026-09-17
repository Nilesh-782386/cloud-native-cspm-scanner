package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.model.PreDeploymentPreview;
import com.nilesh.cspm_scanner.service.PreDeploymentPreviewService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreDeploymentPreviewServiceTest {

    private final PreDeploymentPreviewService service = new PreDeploymentPreviewService();

    @Test
    void preview_unsafeDeploymentReturnsExpectedFindingsAndLowerScore() {
        PreDeploymentPreview preview = service.preview(unsafeDeployment());

        assertEquals(5, preview.totalFindings());
        assertEquals(0, preview.criticalCount());
        assertEquals(4, preview.highCount());
        assertEquals(1, preview.mediumCount());
        assertEquals(32, preview.plannedSecurityScore());
        assertTrue(preview.findings().stream().anyMatch(finding -> "K8S-PSC-001".equals(finding.ruleId())));
        assertEquals("unsafe-demo", preview.findings().get(0).workloadKey());
        assertEquals("<pod-level>", findingByRule(preview, "K8S-PSC-004").resourceName());
        assertEquals("app", findingByRule(preview, "K8S-PSC-001").resourceName());
        assertEquals("app", findingByRule(preview, "K8S-PSC-002").resourceName());
        assertEquals("app", findingByRule(preview, "K8S-PSC-003").resourceName());
        assertEquals("app", findingByRule(preview, "K8S-RES-001").resourceName());
    }

    @Test
    void preview_secureDeploymentReturnsPerfectScoreWithoutFindings() {
        PreDeploymentPreview preview = service.preview(secureDeployment());

        assertEquals(100, preview.plannedSecurityScore());
        assertEquals(0, preview.totalFindings());
    }

      @Test
      void preview_realUnsafeManifestReturnsFindingsAndLowerScore() throws IOException {
        PreDeploymentPreview preview = service.preview(readManifest("unsafe-demo.yaml"));

        assertEquals(5, preview.totalFindings());
        assertEquals(1, preview.criticalCount());
        assertEquals(3, preview.highCount());
        assertEquals(1, preview.mediumCount());
        assertEquals(22, preview.plannedSecurityScore());
      }

      @Test
      void preview_realSecureManifestReturnsPerfectScoreWithoutFindings() throws IOException {
        PreDeploymentPreview preview = service.preview(readManifest("secure-demo.yaml"));

        assertEquals(100, preview.plannedSecurityScore());
        assertEquals(0, preview.totalFindings());
      }

    @Test
    void preview_clusterAdminBindingReturnsCriticalFinding() {
        PreDeploymentPreview preview = service.preview("""
                apiVersion: rbac.authorization.k8s.io/v1
                kind: ClusterRoleBinding
                metadata:
                  name: unsafe-admin
                roleRef:
                  apiGroup: rbac.authorization.k8s.io
                  kind: ClusterRole
                  name: cluster-admin
                subjects:
                - kind: ServiceAccount
                  name: deployer
                  namespace: default
                """);

        assertEquals(1, preview.totalFindings());
        assertEquals(1, preview.criticalCount());
        assertEquals(75, preview.plannedSecurityScore());
        assertEquals("K8S-RBAC-001", preview.findings().get(0).ruleId());
    }

    @Test
    void preview_multiDocumentManifestEvaluatesEachSupportedResource() {
        PreDeploymentPreview preview = service.preview(unsafeDeployment() + "---\n" + clusterAdminBinding());

        assertEquals(6, preview.totalFindings());
        assertEquals(1, preview.criticalCount());
        assertEquals(7, preview.plannedSecurityScore());
    }

    @Test
    void preview_rejectsBlankAndInvalidYaml() {
        assertEquals("manifest must not be blank", assertThrows(
                PreDeploymentPreviewService.PreDeploymentPreviewException.class,
                () -> service.preview("  \n")).getMessage());
        assertEquals("manifest is not valid Kubernetes YAML", assertThrows(
                PreDeploymentPreviewService.PreDeploymentPreviewException.class,
                () -> service.preview("kind: [not valid")).getMessage());
    }

    @Test
    void preview_hasNoPersistenceOrClusterDependencies() {
        assertEquals(PreDeploymentPreviewService.class.getDeclaredFields().length, 3);
        assertEquals(0, java.util.Arrays.stream(PreDeploymentPreviewService.class.getDeclaredFields())
                .filter(field -> field.getType().getName().contains("Repository")
                        || field.getType().getName().contains("KubernetesClient"))
                .count());
    }

    private String unsafeDeployment() {
        return """
                apiVersion: apps/v1
                kind: Deployment
                metadata:
                  name: unsafe-demo
                  namespace: default
                  labels:
                    app: unsafe-demo
                spec:
                  selector:
                    matchLabels:
                      app: unsafe-demo
                  template:
                    metadata:
                      labels:
                        app: unsafe-demo
                    spec:
                      hostNetwork: true
                      securityContext:
                        runAsUser: 0
                      containers:
                      - name: app
                        image: example/app:latest
                        securityContext:
                          privileged: true
                          allowPrivilegeEscalation: true
                        resources: {}
                """;
    }

    private String secureDeployment() {
        return """
                apiVersion: apps/v1
                kind: Deployment
                metadata:
                  name: secure-demo
                  namespace: default
                  labels:
                    app: secure-demo
                spec:
                  selector:
                    matchLabels:
                      app: secure-demo
                  template:
                    metadata:
                      labels:
                        app: secure-demo
                    spec:
                      securityContext:
                        runAsUser: 1000
                      containers:
                      - name: app
                        image: example/app:latest
                        securityContext:
                          privileged: false
                          allowPrivilegeEscalation: false
                        resources:
                          limits:
                            cpu: 100m
                            memory: 128Mi
                """;
    }

    private String clusterAdminBinding() {
        return """
                apiVersion: rbac.authorization.k8s.io/v1
                kind: ClusterRoleBinding
                metadata:
                  name: unsafe-admin
                roleRef:
                  kind: ClusterRole
                  name: cluster-admin
                subjects:
                - kind: ServiceAccount
                  name: deployer
                  namespace: default
                """;
    }

          private String readManifest(String fileName) throws IOException {
            return Files.readString(Path.of("k8s", fileName));
          }

          private com.nilesh.cspm_scanner.model.PreDeploymentFinding findingByRule(
              PreDeploymentPreview preview, String ruleId) {
            return preview.findings().stream()
                .filter(finding -> ruleId.equals(finding.ruleId()))
                .findFirst()
                .orElseThrow();
          }
}