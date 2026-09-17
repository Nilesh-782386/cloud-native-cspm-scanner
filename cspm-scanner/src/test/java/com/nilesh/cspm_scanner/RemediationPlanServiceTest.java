package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.RemediationPlan;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import com.nilesh.cspm_scanner.service.RemediationPlanService;
import com.nilesh.cspm_scanner.service.WorkloadRiskPriorityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RemediationPlanServiceTest {

    private SecurityFindingRepository repository;
    private RemediationPlanService service;

    @BeforeEach
    void setUp() {
        repository = mock(SecurityFindingRepository.class);
        service = new RemediationPlanService(repository, new WorkloadRiskPriorityService(repository));
    }

    @Test
    void getPlan_unsafeDemoUsesFindingDeductionsWithoutCorrelationBonus() {
        List<SecurityFindingEntity> findings = List.of(
                finding("default", "unsafe-demo", "K8S-PSC-001", "HIGH", "Restrict context."),
                finding("default", "unsafe-demo", "K8S-PSC-002", "HIGH", "Disable escalation."),
                finding("default", "unsafe-demo", "K8S-PSC-003", "MEDIUM", "Set limits."),
                finding("default", "unsafe-demo", "K8S-PSC-004", "LOW", "Review host settings."));
        when(repository.findByStatus("OPEN")).thenReturn(findings);

        RemediationPlan plan = service.getPlan();

        assertEquals(41, plan.steps().get(0).estimatedScoreImprovement());
        assertEquals(59, plan.currentClusterScore());
    }

    @Test
    void getPlan_putsCriticalWorkloadFirst() {
        when(repository.findByStatus("OPEN")).thenReturn(List.of(
                finding("default", "high-workload", "HIGH-RULE", "HIGH", "High recommendation."),
                finding("default", "critical-workload", "CRITICAL-RULE", "CRITICAL", "Critical recommendation.")));

        RemediationPlan plan = service.getPlan();

        assertEquals("critical-workload", plan.steps().get(0).workloadKey());
        assertEquals("CRITICAL", plan.steps().get(0).priorityLevel());
    }

    @Test
    void getPlan_projectsCumulativelyAndCapsAt100() {
        when(repository.findByStatus("OPEN")).thenReturn(List.of(
                finding("default", "first", "CRITICAL-RULE", "CRITICAL", "Critical recommendation."),
                finding("default", "second", "HIGH-RULE", "HIGH", "High recommendation."),
                finding("default", "third", "MEDIUM-RULE", "MEDIUM", "Medium recommendation."),
            finding("default", "fourth", "LOW-RULE", "LOW", "Low recommendation."),
            finding("default", "fifth", "CRITICAL-RULE-2", "CRITICAL", "Critical recommendation."),
            finding("default", "sixth", "CRITICAL-RULE-3", "CRITICAL", "Critical recommendation."),
            finding("default", "seventh", "CRITICAL-RULE-4", "CRITICAL", "Critical recommendation.")));

        RemediationPlan plan = service.getPlan();

        assertEquals(25, plan.steps().get(0).projectedClusterScoreAfterRemediation());
        assertEquals(50, plan.steps().get(1).projectedClusterScoreAfterRemediation());
        assertEquals(75, plan.steps().get(2).projectedClusterScoreAfterRemediation());
        assertEquals(100, plan.steps().get(3).projectedClusterScoreAfterRemediation());
        assertEquals(100, plan.steps().get(4).projectedClusterScoreAfterRemediation());
        assertEquals(100, plan.steps().get(6).projectedClusterScoreAfterRemediation());
        assertEquals(100, plan.projectedClusterScoreAfterAllRemediations());
    }

    @Test
    void getPlan_excludesResolvedFindings() {
        when(repository.findByStatus("OPEN")).thenReturn(List.of(
                finding("default", "open-workload", "OPEN-RULE", "LOW", "Open recommendation.")));

        RemediationPlan plan = service.getPlan();

        assertEquals(1, plan.steps().size());
        assertEquals("open-workload", plan.steps().get(0).workloadKey());
        assertEquals(97, plan.currentClusterScore());
    }

    private SecurityFindingEntity finding(String namespace, String workloadKey, String ruleId,
                                          String severity, String recommendation) {
        SecurityFindingEntity finding = BeanUtils.instantiateClass(SecurityFindingEntity.class);
        finding.setNamespace(namespace);
        finding.setWorkloadKey(workloadKey);
        finding.setRuleId(ruleId);
        finding.setSeverity(severity);
        finding.setRecommendation(recommendation);
        finding.setStatus("OPEN");
        return finding;
    }
}