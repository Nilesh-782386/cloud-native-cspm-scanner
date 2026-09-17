package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.RemediationPlan;
import com.nilesh.cspm_scanner.model.RemediationStep;
import com.nilesh.cspm_scanner.model.WorkloadRiskPriority;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RemediationPlanService {

    private static final String NOTE = "Estimate only. This plan does not modify Kubernetes resources.";
    private static final Map<String, Integer> SEVERITY_DEDUCTIONS = Map.of(
            "CRITICAL", 25,
            "HIGH", 15,
            "MEDIUM", 8,
            "LOW", 3
    );

    private final SecurityFindingRepository repository;
    private final WorkloadRiskPriorityService workloadRiskPriorityService;

    public RemediationPlanService(
            SecurityFindingRepository repository,
            WorkloadRiskPriorityService workloadRiskPriorityService) {
        this.repository = repository;
        this.workloadRiskPriorityService = workloadRiskPriorityService;
    }

    public RemediationPlan getPlan() {
        List<SecurityFindingEntity> openFindings = repository.findByStatus("OPEN");
        int currentScore = scoreFor(openFindings);
        if (openFindings.isEmpty()) {
            return new RemediationPlan(100, 100, List.of());
        }

        Map<WorkloadKey, Integer> improvementByWorkload = new HashMap<>();
        for (SecurityFindingEntity finding : openFindings) {
            WorkloadKey key = new WorkloadKey(finding.getNamespace(), finding.getWorkloadKey());
            improvementByWorkload.merge(key, deductionFor(finding.getSeverity()), Integer::sum);
        }

        int projectedScore = currentScore;
        List<RemediationStep> steps = new ArrayList<>();
        int order = 1;
        for (WorkloadRiskPriority priority : workloadRiskPriorityService.getPriorities()) {
            WorkloadKey key = new WorkloadKey(priority.namespace(), priority.workloadKey());
            int improvement = improvementByWorkload.getOrDefault(key, 0);
            projectedScore = Math.min(100, projectedScore + improvement);
            steps.add(new RemediationStep(
                    order++,
                    priority.namespace(),
                    priority.workloadKey(),
                    priority.priorityLevel(),
                    priority.openFindingCount(),
                    improvement,
                    projectedScore,
                    priority.ruleIdsSummary(),
                    priority.topRecommendation(),
                    NOTE));
        }

        return new RemediationPlan(currentScore, projectedScore, steps);
    }

    private int scoreFor(List<SecurityFindingEntity> findings) {
        return Math.max(0, 100 - findings.stream()
                .mapToInt(finding -> deductionFor(finding.getSeverity()))
                .sum());
    }

    private int deductionFor(String severity) {
        return severity == null ? 0 : SEVERITY_DEDUCTIONS.getOrDefault(severity.toUpperCase(), 0);
    }

    private record WorkloadKey(String namespace, String workloadKey) {
    }
}