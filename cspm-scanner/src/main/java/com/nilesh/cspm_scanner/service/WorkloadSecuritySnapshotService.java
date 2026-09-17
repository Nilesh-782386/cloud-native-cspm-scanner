package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.entity.WorkloadSecuritySnapshotEntity;
import com.nilesh.cspm_scanner.entity.SecurityRegressionEventEntity;
import com.nilesh.cspm_scanner.model.SecurityFinding;
import com.nilesh.cspm_scanner.model.WorkloadPosturePoint;
import com.nilesh.cspm_scanner.model.WorkloadPostureTimeline;
import com.nilesh.cspm_scanner.repository.SecurityRegressionEventRepository;
import com.nilesh.cspm_scanner.repository.WorkloadSecuritySnapshotRepository;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class WorkloadSecuritySnapshotService {

    private static final Map<String, Integer> SEVERITY_WEIGHTS = Map.of(
            "CRITICAL", 25,
            "HIGH", 15,
            "MEDIUM", 8,
            "LOW", 3
    );

    private final WorkloadSecuritySnapshotRepository repository;
    private final SecurityRegressionEventRepository regressionEventRepository;
    private final KubernetesClient kubernetesClient;

    public WorkloadSecuritySnapshotService(WorkloadSecuritySnapshotRepository repository,
                                           SecurityRegressionEventRepository regressionEventRepository,
                                           KubernetesClient kubernetesClient) {
        this.repository = repository;
        this.regressionEventRepository = regressionEventRepository;
        this.kubernetesClient = kubernetesClient;
    }

    public void saveSnapshots(List<SecurityFinding> currentFindings, Instant observedAt) {
        Set<WorkloadKey> activeWorkloads = kubernetesClient.pods()
                .inNamespace("default")
                .list()
                .getItems()
                .stream()
                .map(this::toWorkloadKey)
                .filter(workloadKey -> workloadKey.workloadKey() != null)
                .collect(java.util.stream.Collectors.toSet());
        saveSnapshots(currentFindings, observedAt, activeWorkloads);
    }

    public void saveSnapshots(List<SecurityFinding> currentFindings, Instant observedAt,
                              Set<WorkloadKey> activeWorkloads) {
        Map<WorkloadKey, List<SecurityFinding>> findingsByWorkload = new HashMap<>();
        activeWorkloads.forEach(workloadKey -> findingsByWorkload.put(workloadKey, new ArrayList<>()));
        for (SecurityFinding finding : currentFindings) {
            WorkloadKey workloadKey = new WorkloadKey(finding.namespace(), finding.workloadKey());
            findingsByWorkload.computeIfAbsent(workloadKey, ignored -> new ArrayList<>()).add(finding);
        }

        List<WorkloadSecuritySnapshotEntity> snapshots = findingsByWorkload.entrySet().stream()
                .map(entry -> createSnapshot(entry.getKey(), entry.getValue(), observedAt))
                .toList();
        List<WorkloadSecuritySnapshotEntity> savedSnapshots = repository.saveAll(snapshots);
        for (WorkloadSecuritySnapshotEntity currentSnapshot : savedSnapshots) {
            repository.findTopByNamespaceAndWorkloadKeyAndObservedAtBeforeOrderByObservedAtDesc(
                    currentSnapshot.getNamespace(), currentSnapshot.getWorkloadKey(), currentSnapshot.getObservedAt())
                .filter(previousSnapshot -> currentSnapshot.getRiskScore() < previousSnapshot.getRiskScore())
                .ifPresent(previousSnapshot -> regressionEventRepository.save(createRegressionEvent(previousSnapshot, currentSnapshot)));
        }
    }

    private WorkloadKey toWorkloadKey(Pod pod) {
        return new WorkloadKey(pod.getMetadata().getNamespace(), WorkloadIdentity.from(pod));
    }

    public List<WorkloadSecuritySnapshotEntity> getAllSnapshots() {
        return repository.findAllByOrderByObservedAtDesc();
    }

    @Transactional(readOnly = true)
    public WorkloadPostureTimeline getTimeline(String namespace, String workloadKey, int limit) {
        int boundedLimit = Math.max(1, Math.min(50, limit));
        List<WorkloadSecuritySnapshotEntity> snapshots = repository
                .findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(namespace, workloadKey, PageRequest.of(0, boundedLimit));

        List<WorkloadPosturePoint> points = snapshots.stream()
                .map(this::toPosturePoint)
                .toList()
                .reversed();
        return new WorkloadPostureTimeline(namespace, workloadKey, points);
    }

    private WorkloadPosturePoint toPosturePoint(WorkloadSecuritySnapshotEntity snapshot) {
        return new WorkloadPosturePoint(
                snapshot.getObservedAt(),
                snapshot.getRiskScore(),
                snapshot.getOpenFindingCount(),
                snapshot.getCriticalCount(),
                snapshot.getHighCount(),
                snapshot.getMediumCount(),
                snapshot.getLowCount(),
                snapshot.getRuleIdsSummary());
    }

    private WorkloadSecuritySnapshotEntity createSnapshot(WorkloadKey workloadKey,
                                                           List<SecurityFinding> findings,
                                                           Instant observedAt) {
        int deductions = findings.stream()
                .mapToInt(finding -> SEVERITY_WEIGHTS.getOrDefault(normalizeSeverity(finding.severity()), 0))
                .sum();

        WorkloadSecuritySnapshotEntity snapshot = new WorkloadSecuritySnapshotEntity();
        snapshot.setNamespace(workloadKey.namespace());
        snapshot.setWorkloadKey(workloadKey.workloadKey());
        snapshot.setObservedAt(observedAt);
        snapshot.setRuleIdsSummary(findings.stream()
                .map(SecurityFinding::ruleId)
                .distinct()
                .sorted()
                .collect(Collectors.joining(",")));
        snapshot.setOpenFindingCount(findings.size());
        snapshot.setCriticalCount(countBySeverity(findings, "CRITICAL"));
        snapshot.setHighCount(countBySeverity(findings, "HIGH"));
        snapshot.setMediumCount(countBySeverity(findings, "MEDIUM"));
        snapshot.setLowCount(countBySeverity(findings, "LOW"));
        snapshot.setRiskScore(Math.max(0, 100 - deductions));
        return snapshot;
    }

    private int countBySeverity(List<SecurityFinding> findings, String severity) {
        return (int) findings.stream()
                .filter(finding -> severity.equals(normalizeSeverity(finding.severity())))
                .count();
    }

        private SecurityRegressionEventEntity createRegressionEvent(WorkloadSecuritySnapshotEntity previousSnapshot,
                                     WorkloadSecuritySnapshotEntity currentSnapshot) {
        int riskScoreDelta = currentSnapshot.getRiskScore() - previousSnapshot.getRiskScore();
        int newFindingsCount = Math.max(0,
            currentSnapshot.getOpenFindingCount() - previousSnapshot.getOpenFindingCount());

        SecurityRegressionEventEntity event = new SecurityRegressionEventEntity();
        event.setNamespace(currentSnapshot.getNamespace());
        event.setWorkloadKey(currentSnapshot.getWorkloadKey());
        event.setDetectedAt(currentSnapshot.getObservedAt());
        event.setPreviousSnapshotId(previousSnapshot.getId());
        event.setCurrentSnapshotId(currentSnapshot.getId());
        event.setPreviousRiskScore(previousSnapshot.getRiskScore());
        event.setCurrentRiskScore(currentSnapshot.getRiskScore());
        event.setRiskScoreDelta(riskScoreDelta);
        event.setPreviousOpenFindingCount(previousSnapshot.getOpenFindingCount());
        event.setCurrentOpenFindingCount(currentSnapshot.getOpenFindingCount());
        event.setNewFindingsCount(newFindingsCount);
        event.setMessage("Security regression detected for " + currentSnapshot.getWorkloadKey()
            + ": risk score decreased from " + previousSnapshot.getRiskScore()
            + " to " + currentSnapshot.getRiskScore() + ".");
        return event;
        }

    private String normalizeSeverity(String severity) {
        return severity == null ? "" : severity.toUpperCase();
    }

    public record WorkloadKey(String namespace, String workloadKey) {
    }
}