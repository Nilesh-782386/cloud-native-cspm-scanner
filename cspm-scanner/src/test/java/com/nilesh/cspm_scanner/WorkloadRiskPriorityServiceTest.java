package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.WorkloadRiskPriority;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import com.nilesh.cspm_scanner.service.WorkloadRiskPriorityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkloadRiskPriorityServiceTest {

    private final SecurityFindingRepository repository = mock(SecurityFindingRepository.class);
    private final WorkloadRiskPriorityService service = new WorkloadRiskPriorityService(repository);

    @Test
    void getPriorities_appliesCorrelationBonusToMultipleRisks() {
        when(repository.findByStatus("OPEN")).thenReturn(List.of(
                finding("default", "unsafe-demo", "K8S-PSC-001", "HIGH", "Use a restricted security context."),
                finding("default", "unsafe-demo", "K8S-PSC-002", "HIGH", "Disable privilege escalation."),
                finding("default", "unsafe-demo", "K8S-PSC-003", "MEDIUM", "Set resource limits."),
                finding("default", "unsafe-demo", "K8S-PSC-004", "LOW", "Review host settings.")
        ));

        WorkloadRiskPriority priority = service.getPriorities().get(0);

        assertEquals(4, priority.openFindingCount());
        assertEquals(56, priority.priorityScore());
        assertEquals(15, priority.correlationBonus());
        assertEquals("K8S-PSC-001,K8S-PSC-002,K8S-PSC-003,K8S-PSC-004", priority.ruleIdsSummary());
    }

    @Test
    void getPriorities_ranksCriticalWorkloadFirst() {
        when(repository.findByStatus("OPEN")).thenReturn(List.of(
                finding("default", "high-workload", "HIGH-RULE", "HIGH", "High recommendation."),
                finding("default", "critical-workload", "CRITICAL-RULE", "CRITICAL", "Critical recommendation.")
        ));

        List<WorkloadRiskPriority> priorities = service.getPriorities();

        assertEquals("critical-workload", priorities.get(0).workloadKey());
        assertEquals("CRITICAL", priorities.get(0).priorityLevel());
    }

    @Test
    void getPriorities_excludesResolvedFindingsByReadingOpenStatus() {
        when(repository.findByStatus("OPEN")).thenReturn(List.of(
                finding("default", "workload-1", "OPEN-RULE", "LOW", "Open recommendation.")
        ));

        List<WorkloadRiskPriority> priorities = service.getPriorities();

        verify(repository).findByStatus("OPEN");
        assertEquals(1, priorities.size());
        assertEquals(1, priorities.get(0).openFindingCount());
    }

    @Test
    void getPriorities_calculatesLevelAndUsesHighestSeverityRecommendation() {
        when(repository.findByStatus("OPEN")).thenReturn(List.of(
                finding("default", "workload-1", "LOW-RULE", "LOW", "Low recommendation."),
                finding("default", "workload-1", "HIGH-RULE", "HIGH", "Highest severity recommendation."),
                finding("default", "workload-1", "MEDIUM-RULE", "MEDIUM", "Medium recommendation.")
        ));

        WorkloadRiskPriority priority = service.getPriorities().get(0);

        assertEquals(36, priority.priorityScore());
        assertEquals(10, priority.correlationBonus());
        assertEquals("MEDIUM", priority.priorityLevel());
        assertEquals("Highest severity recommendation.", priority.topRecommendation());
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