package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import com.nilesh.cspm_scanner.service.FindingCsvReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FindingCsvReportServiceTest {

    private SecurityFindingRepository securityFindingRepository;
    private FindingCsvReportService findingCsvReportService;

    @BeforeEach
    void setUp() {
        securityFindingRepository = mock(SecurityFindingRepository.class);
        findingCsvReportService = new FindingCsvReportService(securityFindingRepository);
    }

    @Test
    void generateFindingsCsv_includesHeaderAndFindingValues() {
        UUID id = UUID.fromString("11111111-1111-1111-1111-111111111111");
        SecurityFindingEntity finding = findingEntity(
                id,
                "K8S-PSC-001",
                "CRITICAL",
                "default",
                "team,cluster",
                "api-pod",
                "api-container",
                "OPEN",
                "Evidence value",
                "Fix with restricted container settings",
                Instant.parse("2025-01-01T00:00:00Z"),
                Instant.parse("2025-01-01T00:05:00Z"),
                null
        );
        when(securityFindingRepository.findByOrderByLastObservedAtDesc()).thenReturn(List.of(finding));

        String csv = findingCsvReportService.generateFindingsCsv();

        assertTrue(csv.startsWith("ID,Rule ID,Severity,Namespace,Workload Key,Pod Name,Container,Status,First Detected,Last Observed,Resolved At,Evidence,Recommendation\n"));
        assertTrue(csv.contains(id.toString()));
        assertTrue(csv.contains("K8S-PSC-001"));
        assertTrue(csv.contains("CRITICAL"));
        assertTrue(csv.contains("default"));
        assertTrue(csv.contains("team,cluster"));
        assertTrue(csv.contains("api-pod"));
        assertTrue(csv.contains("api-container"));
        assertTrue(csv.contains("OPEN"));
        assertTrue(csv.contains("Evidence value"));
        assertTrue(csv.contains("Fix with restricted container settings"));
    }

    @Test
    void generateFindingsCsv_escapesCommasAndQuotes() {
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222222");
        SecurityFindingEntity finding = findingEntity(
                id,
                "K8S-PSC-002",
                "HIGH",
                "prod,west",
                "workload,alpha",
                "pod,with,commas",
                "container\"quoted\"",
                "OPEN",
                "Evidence says \"hello\", and more",
                "Recommendation says \"keep it safe\"",
                Instant.parse("2025-01-02T00:00:00Z"),
                Instant.parse("2025-01-02T00:05:00Z"),
                null
        );
        when(securityFindingRepository.findByOrderByLastObservedAtDesc()).thenReturn(List.of(finding));

        String csv = findingCsvReportService.generateFindingsCsv();

        assertTrue(csv.contains("\"prod,west\""));
        assertTrue(csv.contains("\"workload,alpha\""));
        assertTrue(csv.contains("\"pod,with,commas\""));
        assertTrue(csv.contains("\"container\"\"quoted\"\"\""));
        assertTrue(csv.contains("\"Evidence says \"\"hello\"\", and more\""));
        assertTrue(csv.contains("\"Recommendation says \"\"keep it safe\"\"\""));
    }

    private SecurityFindingEntity findingEntity(UUID id, String ruleId, String severity, String namespace,
                                               String workloadKey, String podName, String containerName,
                                               String status, String evidence, String recommendation,
                                               Instant firstDetectedAt, Instant lastObservedAt, Instant resolvedAt) {
        SecurityFindingEntity entity = BeanUtils.instantiateClass(SecurityFindingEntity.class);
        entity.setId(id);
        entity.setFingerprint(ruleId + "|" + namespace + "|" + workloadKey + "|" + containerName);
        entity.setRuleId(ruleId);
        entity.setSeverity(severity);
        entity.setNamespace(namespace);
        entity.setPodName(podName);
        entity.setContainerName(containerName);
        entity.setEvidence(evidence);
        entity.setRecommendation(recommendation);
        entity.setWorkloadKey(workloadKey);
        entity.setStatus(status);
        entity.setFirstDetectedAt(firstDetectedAt);
        entity.setLastObservedAt(lastObservedAt);
        entity.setResolvedAt(resolvedAt);
        return entity;
    }
}
