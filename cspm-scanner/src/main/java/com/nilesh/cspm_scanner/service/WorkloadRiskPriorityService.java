package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.WorkloadRiskPriority;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class WorkloadRiskPriorityService {

    private static final Map<String, Integer> SEVERITY_WEIGHTS = Map.of(
            "CRITICAL", 25,
            "HIGH", 15,
            "MEDIUM", 8,
            "LOW", 3
    );

    private static final Map<String, Integer> SEVERITY_RANKS = Map.of(
            "CRITICAL", 4,
            "HIGH", 3,
            "MEDIUM", 2,
            "LOW", 1
    );

    private final SecurityFindingRepository repository;

    public WorkloadRiskPriorityService(SecurityFindingRepository repository) {
        this.repository = repository;
    }

    public List<WorkloadRiskPriority> getPriorities() {
        Map<WorkloadKey, List<SecurityFindingEntity>> findingsByWorkload = new HashMap<>();
        for (SecurityFindingEntity finding : repository.findByStatus("OPEN")) {
            WorkloadKey workloadKey = new WorkloadKey(finding.getNamespace(), finding.getWorkloadKey());
            findingsByWorkload.computeIfAbsent(workloadKey, ignored -> new ArrayList<>()).add(finding);
        }

        return findingsByWorkload.entrySet().stream()
                .map(entry -> createPriority(entry.getKey(), entry.getValue()))
                .sorted(Comparator
                        .comparing((WorkloadRiskPriority priority) -> "CRITICAL".equals(priority.priorityLevel()) ? 0 : 1)
                        .thenComparing(WorkloadRiskPriority::priorityScore, Comparator.reverseOrder())
                        .thenComparing(WorkloadRiskPriority::workloadKey, Comparator.nullsFirst(String::compareTo)))
                .toList();
    }

    private WorkloadRiskPriority createPriority(WorkloadKey workloadKey, List<SecurityFindingEntity> findings) {
        int criticalCount = countBySeverity(findings, "CRITICAL");
        int highCount = countBySeverity(findings, "HIGH");
        int mediumCount = countBySeverity(findings, "MEDIUM");
        int lowCount = countBySeverity(findings, "LOW");
        int baseScore = findings.stream()
                .mapToInt(finding -> SEVERITY_WEIGHTS.getOrDefault(normalizeSeverity(finding.getSeverity()), 0))
                .sum();
        int distinctRuleCount = (int) findings.stream()
                .map(SecurityFindingEntity::getRuleId)
                .distinct()
                .count();
        int correlationBonus = Math.min(15, Math.max(0, distinctRuleCount - 1) * 5);
        int priorityScore = Math.min(100, baseScore + correlationBonus);
        String priorityLevel = criticalCount > 0
                ? "CRITICAL"
                : priorityScore >= 40 ? "HIGH" : priorityScore >= 15 ? "MEDIUM" : "LOW";

        String ruleIdsSummary = findings.stream()
                .map(SecurityFindingEntity::getRuleId)
                .distinct()
                .sorted()
                .collect(Collectors.joining(","));
        String topRecommendation = findings.stream()
                .sorted(Comparator
                        .comparingInt((SecurityFindingEntity finding) -> severityRank(finding.getSeverity()))
                        .reversed()
                        .thenComparing(SecurityFindingEntity::getRuleId, Comparator.nullsFirst(String::compareTo)))
                .map(SecurityFindingEntity::getRecommendation)
                .findFirst()
                .orElse("");

        return new WorkloadRiskPriority(
                workloadKey.namespace(),
                workloadKey.workloadKey(),
                findings.size(),
                criticalCount,
                highCount,
                mediumCount,
                lowCount,
                priorityScore,
                correlationBonus,
                priorityLevel,
                ruleIdsSummary,
                topRecommendation);
    }

    private int countBySeverity(List<SecurityFindingEntity> findings, String severity) {
        return (int) findings.stream()
                .filter(finding -> severity.equals(normalizeSeverity(finding.getSeverity())))
                .count();
    }

    private int severityRank(String severity) {
        return SEVERITY_RANKS.getOrDefault(normalizeSeverity(severity), 0);
    }

    private String normalizeSeverity(String severity) {
        return severity == null ? "" : severity.toUpperCase();
    }

    private record WorkloadKey(String namespace, String workloadKey) {
    }
}