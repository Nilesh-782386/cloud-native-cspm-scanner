package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.entity.FindingEventEntity;
import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.SecurityFinding;
import com.nilesh.cspm_scanner.repository.FindingEventRepository;
import com.nilesh.cspm_scanner.repository.ScanRunRepository;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import com.nilesh.cspm_scanner.service.AllowPrivilegeEscalationScanService;
import com.nilesh.cspm_scanner.service.ClusterAdminServiceAccountScanService;
import com.nilesh.cspm_scanner.service.FindingLifecycleService;
import com.nilesh.cspm_scanner.service.HostNetworkScanService;
import com.nilesh.cspm_scanner.service.MissingResourceLimitsScanService;
import com.nilesh.cspm_scanner.service.PrivilegedContainerScanService;
import com.nilesh.cspm_scanner.service.RunAsRootScanService;
import com.nilesh.cspm_scanner.service.WorkloadSecuritySnapshotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FindingLifecycleServiceTest {

    private PrivilegedContainerScanService privilegedContainerScanService;
    private AllowPrivilegeEscalationScanService allowPrivilegeEscalationScanService;
    private RunAsRootScanService runAsRootScanService;
    private HostNetworkScanService hostNetworkScanService;
    private MissingResourceLimitsScanService missingResourceLimitsScanService;
    private ClusterAdminServiceAccountScanService clusterAdminServiceAccountScanService;
    private SecurityFindingRepository repository;
    private FindingEventRepository findingEventRepository;
    private ScanRunRepository scanRunRepository;
    private WorkloadSecuritySnapshotService workloadSecuritySnapshotService;

    private FindingLifecycleService service;

    @BeforeEach
    void setUp() {
        privilegedContainerScanService = mock(PrivilegedContainerScanService.class);
        allowPrivilegeEscalationScanService = mock(AllowPrivilegeEscalationScanService.class);
        runAsRootScanService = mock(RunAsRootScanService.class);
        hostNetworkScanService = mock(HostNetworkScanService.class);
        missingResourceLimitsScanService = mock(MissingResourceLimitsScanService.class);
        clusterAdminServiceAccountScanService = mock(ClusterAdminServiceAccountScanService.class);
        repository = mock(SecurityFindingRepository.class);
        findingEventRepository = mock(FindingEventRepository.class);
        scanRunRepository = mock(ScanRunRepository.class);
        workloadSecuritySnapshotService = mock(WorkloadSecuritySnapshotService.class);

        service = new FindingLifecycleService(
                privilegedContainerScanService,
                allowPrivilegeEscalationScanService,
                runAsRootScanService,
                hostNetworkScanService,
                missingResourceLimitsScanService,
                clusterAdminServiceAccountScanService,
                repository,
                findingEventRepository,
                scanRunRepository,
                workloadSecuritySnapshotService
        );
    }

    @Test
    void runPrivilegedContainerScan_persistsNewDetectedFindingAsOpen() {
        SecurityFinding finding = finding("K8S-PSC-001", "CRITICAL", "default", "api", "app", "evidence", "recommendation", "workload-1");
        when(privilegedContainerScanService.scan()).thenReturn(List.of(finding));
        when(allowPrivilegeEscalationScanService.scan()).thenReturn(Collections.emptyList());
        when(runAsRootScanService.scan()).thenReturn(Collections.emptyList());
        when(hostNetworkScanService.scan()).thenReturn(Collections.emptyList());
        when(missingResourceLimitsScanService.scan()).thenReturn(Collections.emptyList());
        when(clusterAdminServiceAccountScanService.scan()).thenReturn(Collections.emptyList());
        when(repository.findByFingerprint(fingerprintFor(finding))).thenReturn(Optional.empty());
        when(repository.findByStatus("OPEN")).thenReturn(Collections.emptyList());
        when(repository.findByOrderByLastObservedAtDesc()).thenReturn(Collections.emptyList());

        service.runPrivilegedContainerScan();

        var saveCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(saveCaptor.capture());
        List<?> savedEntities = saveCaptor.getValue();
        assertEquals(1, savedEntities.size());
        SecurityFindingEntity entity = (SecurityFindingEntity) savedEntities.get(0);
        assertEquals("OPEN", entity.getStatus());
        assertEquals(finding.ruleId(), entity.getRuleId());
        assertEquals(fingerprintFor(finding), entity.getFingerprint());

        var eventCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(findingEventRepository).saveAll(eventCaptor.capture());
        List<?> auditEvents = eventCaptor.getValue();
        assertEquals(1, auditEvents.size());
        FindingEventEntity auditEvent = (FindingEventEntity) auditEvents.get(0);
        assertEquals("OPENED", auditEvent.getEventType());
    }

    @Test
    void runPrivilegedContainerScan_resolvesOpenFindingMissingFromNextScan() {
        SecurityFindingEntity existing = entity("OPEN", "K8S-PSC-001", "default", "api", "app", "workload-1");
        existing.setFingerprint("K8S-PSC-001|default|workload-1|app");

        when(privilegedContainerScanService.scan()).thenReturn(Collections.emptyList());
        when(allowPrivilegeEscalationScanService.scan()).thenReturn(Collections.emptyList());
        when(runAsRootScanService.scan()).thenReturn(Collections.emptyList());
        when(hostNetworkScanService.scan()).thenReturn(Collections.emptyList());
        when(missingResourceLimitsScanService.scan()).thenReturn(Collections.emptyList());
        when(clusterAdminServiceAccountScanService.scan()).thenReturn(Collections.emptyList());
        when(repository.findByStatus("OPEN")).thenReturn(List.of(existing));
        when(repository.findByOrderByLastObservedAtDesc()).thenReturn(List.of(existing));

        service.runPrivilegedContainerScan();

        assertEquals("RESOLVED", existing.getStatus());
        assertNotNull(existing.getResolvedAt());

        var eventCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(findingEventRepository).saveAll(eventCaptor.capture());
        List<?> auditEvents = eventCaptor.getValue();
        assertEquals(1, auditEvents.size());
        FindingEventEntity event = (FindingEventEntity) auditEvents.get(0);
        assertEquals("RESOLVED", event.getEventType());
    }

    @Test
    void runPrivilegedContainerScan_reopensResolvedFindingAndRecordsReopenedAuditEvent() {
        SecurityFinding finding = finding("K8S-PSC-001", "HIGH", "default", "api", "app", "evidence", "recommendation", "workload-1");
        SecurityFindingEntity resolved = entity("RESOLVED", "K8S-PSC-001", "default", "api", "app", "workload-1");
        resolved.setFingerprint(fingerprintFor(finding));

        when(privilegedContainerScanService.scan()).thenReturn(List.of(finding));
        when(allowPrivilegeEscalationScanService.scan()).thenReturn(Collections.emptyList());
        when(runAsRootScanService.scan()).thenReturn(Collections.emptyList());
        when(hostNetworkScanService.scan()).thenReturn(Collections.emptyList());
        when(missingResourceLimitsScanService.scan()).thenReturn(Collections.emptyList());
        when(clusterAdminServiceAccountScanService.scan()).thenReturn(Collections.emptyList());
        when(repository.findByFingerprint(fingerprintFor(finding))).thenReturn(Optional.of(resolved));
        when(repository.findByStatus("OPEN")).thenReturn(Collections.emptyList());
        when(repository.findByOrderByLastObservedAtDesc()).thenReturn(List.of(resolved));

        service.runPrivilegedContainerScan();

        assertEquals("OPEN", resolved.getStatus());
        assertEquals(finding.ruleId(), resolved.getRuleId());

        var eventCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(findingEventRepository).saveAll(eventCaptor.capture());
        List<?> auditEvents = eventCaptor.getValue();
        assertEquals(1, auditEvents.size());
        FindingEventEntity event = (FindingEventEntity) auditEvents.get(0);
        assertEquals("REOPENED", event.getEventType());
    }

    @Test
    void runPrivilegedContainerScan_ignoresUnchangedOpenFindingWithoutDuplicateAuditEvent() {
        SecurityFinding finding = finding("K8S-PSC-001", "MEDIUM", "default", "api", "app", "evidence", "recommendation", "workload-1");
        SecurityFindingEntity existing = entity("OPEN", "K8S-PSC-001", "default", "api", "app", "workload-1");
        existing.setFingerprint(fingerprintFor(finding));

        when(privilegedContainerScanService.scan()).thenReturn(List.of(finding));
        when(allowPrivilegeEscalationScanService.scan()).thenReturn(Collections.emptyList());
        when(runAsRootScanService.scan()).thenReturn(Collections.emptyList());
        when(hostNetworkScanService.scan()).thenReturn(Collections.emptyList());
        when(missingResourceLimitsScanService.scan()).thenReturn(Collections.emptyList());
        when(clusterAdminServiceAccountScanService.scan()).thenReturn(Collections.emptyList());
        when(repository.findByFingerprint(fingerprintFor(finding))).thenReturn(Optional.of(existing));
        when(repository.findByStatus("OPEN")).thenReturn(List.of(existing));
        when(repository.findByOrderByLastObservedAtDesc()).thenReturn(List.of(existing));

        service.runPrivilegedContainerScan();

        assertEquals("OPEN", existing.getStatus());
        verify(findingEventRepository, never()).saveAll(anyList());
    }

    private SecurityFinding finding(String ruleId, String severity, String namespace, String podName,
                                   String containerName, String evidence, String recommendation, String workloadKey) {
        return new SecurityFinding(ruleId, severity, namespace, podName, containerName, evidence, recommendation, workloadKey);
    }

    private SecurityFindingEntity entity(String status, String ruleId, String namespace, String podName,
                                        String containerName, String workloadKey) {
        SecurityFindingEntity entity = BeanUtils.instantiateClass(SecurityFindingEntity.class);
        entity.setStatus(status);
        entity.setRuleId(ruleId);
        entity.setSeverity("HIGH");
        entity.setNamespace(namespace);
        entity.setPodName(podName);
        entity.setContainerName(containerName);
        entity.setEvidence("evidence");
        entity.setRecommendation("recommendation");
        entity.setWorkloadKey(workloadKey);
        entity.setFirstDetectedAt(Instant.now());
        entity.setLastObservedAt(Instant.now());
        return entity;
    }

    private String fingerprintFor(SecurityFinding finding) {
        return finding.ruleId() + "|" + finding.namespace() + "|" + finding.workloadKey() + "|" + finding.containerName();
    }
}
