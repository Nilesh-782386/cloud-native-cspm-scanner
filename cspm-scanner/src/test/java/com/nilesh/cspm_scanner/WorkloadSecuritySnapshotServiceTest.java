package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.entity.WorkloadSecuritySnapshotEntity;
import com.nilesh.cspm_scanner.model.SecurityFinding;
import com.nilesh.cspm_scanner.repository.WorkloadSecuritySnapshotRepository;
import com.nilesh.cspm_scanner.repository.SecurityRegressionEventRepository;
import com.nilesh.cspm_scanner.service.WorkloadSecuritySnapshotService;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

class WorkloadSecuritySnapshotServiceTest {

    private final WorkloadSecuritySnapshotRepository repository = mock(WorkloadSecuritySnapshotRepository.class);
    private final SecurityRegressionEventRepository regressionEventRepository = mock(SecurityRegressionEventRepository.class);
        private final KubernetesClient kubernetesClient = mock(KubernetesClient.class);
        private final WorkloadSecuritySnapshotService service = new WorkloadSecuritySnapshotService(repository, regressionEventRepository, kubernetesClient);

    @BeforeEach
    void setUp() {
        when(repository.saveAll(anyList())).thenAnswer(invocation -> {
            List<WorkloadSecuritySnapshotEntity> snapshots = invocation.getArgument(0);
            snapshots.forEach(snapshot -> snapshot.setId(java.util.UUID.randomUUID()));
            return snapshots;
        });
    }

    @Test
    void saveSnapshots_groupsFindingsByNamespaceAndWorkloadAndSortsRuleIds() {
        Instant observedAt = Instant.parse("2026-09-16T10:00:00Z");

        service.saveSnapshots(List.of(
                finding("K8S-PSC-002", "LOW", "default", "workload-1"),
                finding("K8S-PSC-001", "HIGH", "default", "workload-1"),
                finding("K8S-PSC-001", "CRITICAL", "default", "workload-1"),
                finding("K8S-PSC-003", "MEDIUM", "security", "workload-2")
        ), observedAt, Set.of(workload("default", "workload-1"), workload("security", "workload-2")));

        var saveCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(saveCaptor.capture());
        List<?> savedSnapshots = saveCaptor.getValue();
        assertEquals(2, savedSnapshots.size());

        WorkloadSecuritySnapshotEntity first = findSnapshot(savedSnapshots, "default", "workload-1");
        assertEquals("K8S-PSC-001,K8S-PSC-002", first.getRuleIdsSummary());
        assertEquals(3, first.getOpenFindingCount());
        assertEquals(observedAt, first.getObservedAt());
    }

    @Test
    void saveSnapshots_calculatesWeightedRiskScoreAndFloorsAtZero() {
        service.saveSnapshots(List.of(
                finding("critical-1", "CRITICAL", "default", "workload-1"),
                finding("critical-2", "CRITICAL", "default", "workload-1"),
                finding("critical-3", "CRITICAL", "default", "workload-1"),
                finding("critical-4", "CRITICAL", "default", "workload-1"),
                finding("high-1", "HIGH", "default", "workload-1"),
                finding("medium-1", "MEDIUM", "default", "workload-1"),
                finding("low-1", "LOW", "default", "workload-1"),
                finding("low-2", "LOW", "default", "workload-1")
        ), Instant.now(), Set.of(workload("default", "workload-1")));

        var saveCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(saveCaptor.capture());
        WorkloadSecuritySnapshotEntity snapshot = (WorkloadSecuritySnapshotEntity) saveCaptor.getValue().get(0);
        assertEquals(0, snapshot.getRiskScore());
        assertEquals(4, snapshot.getCriticalCount());
        assertEquals(1, snapshot.getHighCount());
        assertEquals(1, snapshot.getMediumCount());
        assertEquals(2, snapshot.getLowCount());
    }

    @Test
    void saveSnapshots_createsEventWhenRiskScoreDecreasesWithCorrectDeltaAndNewFindingCount() {
        WorkloadSecuritySnapshotEntity previous = snapshot("default", "unsafe-demo", 100, 2,
                Instant.parse("2026-09-15T10:00:00Z"));
        previous.setId(java.util.UUID.randomUUID());
        Instant observedAt = Instant.parse("2026-09-16T10:00:00Z");
        when(repository.findTopByNamespaceAndWorkloadKeyAndObservedAtBeforeOrderByObservedAtDesc(
                "default", "unsafe-demo", observedAt)).thenReturn(java.util.Optional.of(previous));

        service.saveSnapshots(List.of(
                finding("critical-1", "CRITICAL", "default", "unsafe-demo"),
                finding("critical-2", "CRITICAL", "default", "unsafe-demo"),
                finding("low-1", "LOW", "default", "unsafe-demo")
        ), observedAt, Set.of(workload("default", "unsafe-demo")));

        var snapshotCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(snapshotCaptor.capture());
        WorkloadSecuritySnapshotEntity savedCurrent = (WorkloadSecuritySnapshotEntity) snapshotCaptor.getValue().get(0);
        var eventCaptor = org.mockito.ArgumentCaptor.forClass(com.nilesh.cspm_scanner.entity.SecurityRegressionEventEntity.class);
        verify(regressionEventRepository).save(eventCaptor.capture());
        var event = eventCaptor.getValue();
        assertEquals(previous.getId(), event.getPreviousSnapshotId());
        assertEquals(savedCurrent.getId(), event.getCurrentSnapshotId());
        assertEquals(-53, event.getRiskScoreDelta());
        assertEquals(1, event.getNewFindingsCount());
        assertEquals("Security regression detected for unsafe-demo: risk score decreased from 100 to 47.", event.getMessage());
    }

    @Test
    void saveSnapshots_doesNotCreateEventWhenScoreIsUnchanged() {
        WorkloadSecuritySnapshotEntity previous = snapshot("default", "workload-1", 75, 1,
                Instant.parse("2026-09-15T10:00:00Z"));
        previous.setId(java.util.UUID.randomUUID());
        when(repository.findTopByNamespaceAndWorkloadKeyAndObservedAtBeforeOrderByObservedAtDesc(
                eq("default"), eq("workload-1"), any(Instant.class))).thenReturn(java.util.Optional.of(previous));

        service.saveSnapshots(List.of(finding("rule", "CRITICAL", "default", "workload-1")),
                Instant.parse("2026-09-16T10:00:00Z"), Set.of(workload("default", "workload-1")));

        verify(regressionEventRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void saveSnapshots_doesNotCreateEventWhenScoreImproves() {
        WorkloadSecuritySnapshotEntity previous = snapshot("default", "workload-1", 50, 4,
                Instant.parse("2026-09-15T10:00:00Z"));
        previous.setId(java.util.UUID.randomUUID());
        when(repository.findTopByNamespaceAndWorkloadKeyAndObservedAtBeforeOrderByObservedAtDesc(
                eq("default"), eq("workload-1"), any(Instant.class))).thenReturn(java.util.Optional.of(previous));

        service.saveSnapshots(List.of(finding("rule", "CRITICAL", "default", "workload-1")),
                Instant.parse("2026-09-16T10:00:00Z"), Set.of(workload("default", "workload-1")));

        verify(regressionEventRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void saveSnapshots_createsZeroFindingBaselineForSafeWorkload() {
        Instant observedAt = Instant.parse("2026-09-16T10:00:00Z");

        service.saveSnapshots(List.of(), observedAt, Set.of(workload("default", "unsafe-demo")));

        var saveCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(saveCaptor.capture());
        WorkloadSecuritySnapshotEntity snapshot = (WorkloadSecuritySnapshotEntity) saveCaptor.getValue().get(0);
        assertEquals(0, snapshot.getOpenFindingCount());
        assertEquals(0, snapshot.getCriticalCount());
        assertEquals(0, snapshot.getHighCount());
        assertEquals(0, snapshot.getMediumCount());
        assertEquals(0, snapshot.getLowCount());
        assertEquals(100, snapshot.getRiskScore());
        assertEquals("", snapshot.getRuleIdsSummary());
    }

    @Test
    void saveSnapshots_createsRegressionWhenSafeWorkloadBecomesUnsafe() {
        Instant safeObservedAt = Instant.parse("2026-09-16T10:00:00Z");
        Instant unsafeObservedAt = Instant.parse("2026-09-16T11:00:00Z");
        when(repository.findTopByNamespaceAndWorkloadKeyAndObservedAtBeforeOrderByObservedAtDesc(
                eq("default"), eq("unsafe-demo"), eq(unsafeObservedAt)))
                .thenAnswer(invocation -> {
                    WorkloadSecuritySnapshotEntity baseline = snapshot("default", "unsafe-demo", 100, 0, safeObservedAt);
                    baseline.setId(java.util.UUID.randomUUID());
                    return java.util.Optional.of(baseline);
                });

        service.saveSnapshots(List.of(), safeObservedAt, Set.of(workload("default", "unsafe-demo")));
        service.saveSnapshots(List.of(finding("critical-1", "CRITICAL", "default", "unsafe-demo")),
                unsafeObservedAt, Set.of(workload("default", "unsafe-demo")));

        verify(regressionEventRepository).save(org.mockito.ArgumentMatchers.any());
    }

    private SecurityFinding finding(String ruleId, String severity, String namespace, String workloadKey) {
        return new SecurityFinding(ruleId, severity, namespace, "pod", "container", "evidence", "recommendation", workloadKey);
    }

        private WorkloadSecuritySnapshotService.WorkloadKey workload(String namespace, String workloadKey) {
                return new WorkloadSecuritySnapshotService.WorkloadKey(namespace, workloadKey);
        }

    private WorkloadSecuritySnapshotEntity findSnapshot(List<?> snapshots, String namespace, String workloadKey) {
        return snapshots.stream()
                .map(WorkloadSecuritySnapshotEntity.class::cast)
                .filter(snapshot -> namespace.equals(snapshot.getNamespace()) && workloadKey.equals(snapshot.getWorkloadKey()))
                .findFirst()
                .orElseThrow();
    }

    private WorkloadSecuritySnapshotEntity snapshot(String namespace, String workloadKey, int riskScore,
                                                    int openFindingCount, Instant observedAt) {
        WorkloadSecuritySnapshotEntity snapshot = new WorkloadSecuritySnapshotEntity();
        snapshot.setNamespace(namespace);
        snapshot.setWorkloadKey(workloadKey);
        snapshot.setRiskScore(riskScore);
        snapshot.setOpenFindingCount(openFindingCount);
        snapshot.setObservedAt(observedAt);
        return snapshot;
    }
}