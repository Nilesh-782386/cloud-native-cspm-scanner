package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.entity.WorkloadSecuritySnapshotEntity;
import com.nilesh.cspm_scanner.model.WorkloadPostureTimeline;
import com.nilesh.cspm_scanner.repository.SecurityRegressionEventRepository;
import com.nilesh.cspm_scanner.repository.WorkloadSecuritySnapshotRepository;
import com.nilesh.cspm_scanner.service.WorkloadSecuritySnapshotService;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkloadPostureTimelineTest {

    private WorkloadSecuritySnapshotRepository repository;
    private WorkloadSecuritySnapshotService service;

    @BeforeEach
    void setUp() {
        repository = mock(WorkloadSecuritySnapshotRepository.class);
        service = new WorkloadSecuritySnapshotService(
                repository, mock(SecurityRegressionEventRepository.class), mock(KubernetesClient.class));
    }

    @Test
    void getTimeline_filtersByNamespaceAndWorkload() {
        when(repository.findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(
                eq("default"), eq("unsafe-demo"), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(List.of(snapshot("default", "unsafe-demo", "2026-09-16T10:00:00Z")));

        WorkloadPostureTimeline timeline = service.getTimeline("default", "unsafe-demo", 12);

        verify(repository).findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(
                eq("default"), eq("unsafe-demo"), org.mockito.ArgumentMatchers.any(Pageable.class));
        assertEquals("default", timeline.namespace());
        assertEquals("unsafe-demo", timeline.workloadKey());
        assertEquals(1, timeline.points().size());
    }

    @Test
    void getTimeline_usesNewestLimitedResultsAndReturnsOldestFirst() {
        when(repository.findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(
                eq("default"), eq("unsafe-demo"), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(2);
                    assertEquals(2, pageable.getPageSize());
                    return List.of(
                            snapshot("default", "unsafe-demo", "2026-09-16T12:00:00Z"),
                            snapshot("default", "unsafe-demo", "2026-09-16T11:00:00Z"));
                });

        WorkloadPostureTimeline timeline = service.getTimeline("default", "unsafe-demo", 2);

        assertEquals(Instant.parse("2026-09-16T11:00:00Z"), timeline.points().get(0).observedAt());
        assertEquals(Instant.parse("2026-09-16T12:00:00Z"), timeline.points().get(1).observedAt());
    }

    @Test
    void getTimeline_returnsEmptyPointsWhenNoSnapshotsExist() {
        when(repository.findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(
                eq("default"), eq("missing"), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(List.of());

        WorkloadPostureTimeline timeline = service.getTimeline("default", "missing", 12);

        assertEquals(List.of(), timeline.points());
    }

    @Test
    void getTimeline_clampsLimitToOneThroughFifty() {
        when(repository.findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(
                eq("default"), eq("unsafe-demo"), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenAnswer(invocation -> List.of());

        service.getTimeline("default", "unsafe-demo", 0);
        service.getTimeline("default", "unsafe-demo", 99);

        var captor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(repository, times(2)).findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(
                eq("default"), eq("unsafe-demo"), captor.capture());
        assertEquals(1, captor.getAllValues().get(0).getPageSize());
        assertEquals(50, captor.getAllValues().get(1).getPageSize());
    }

    private WorkloadSecuritySnapshotEntity snapshot(String namespace, String workloadKey, String observedAt) {
        WorkloadSecuritySnapshotEntity snapshot = new WorkloadSecuritySnapshotEntity();
        snapshot.setNamespace(namespace);
        snapshot.setWorkloadKey(workloadKey);
        snapshot.setObservedAt(Instant.parse(observedAt));
        snapshot.setRiskScore(75);
        snapshot.setOpenFindingCount(2);
        snapshot.setCriticalCount(1);
        snapshot.setHighCount(1);
        snapshot.setMediumCount(0);
        snapshot.setLowCount(0);
        snapshot.setRuleIdsSummary("RULE-001,RULE-002");
        return snapshot;
    }
}