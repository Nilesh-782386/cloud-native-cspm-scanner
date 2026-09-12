package com.nilesh.cspm_scanner;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.DashboardSummary;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import com.nilesh.cspm_scanner.service.DashboardSummaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DashboardSummaryServiceTest {

    private SecurityFindingRepository securityFindingRepository;
    private DashboardSummaryService dashboardSummaryService;

    @BeforeEach
    void setUp() {
        securityFindingRepository = mock(SecurityFindingRepository.class);
        dashboardSummaryService = new DashboardSummaryService(securityFindingRepository);
    }

    @Test
    void getSummary_emptyFindings_returnsPerfectScore() {
        when(securityFindingRepository.findAll()).thenReturn(List.of());

        DashboardSummary summary = dashboardSummaryService.getSummary();

        assertEquals(100, summary.securityScore());
        assertEquals(0, summary.openFindings());
        assertEquals(0, summary.resolvedFindings());
    }

    @Test
    void getSummary_openFindings_usesProductionPenaltyRules() {
        when(securityFindingRepository.findAll()).thenReturn(List.of(
                finding("OPEN", "CRITICAL"),
                finding("OPEN", "HIGH"),
                finding("OPEN", "MEDIUM"),
                finding("OPEN", "LOW"),
                finding("OPEN", "LOW"),
                finding("OPEN", "HIGH")
        ));

        DashboardSummary summary = dashboardSummaryService.getSummary();

        assertEquals(100 - (25 * 1) - (15 * 2) - (8 * 1) - (3 * 2), summary.securityScore());
        assertEquals(6, summary.openFindings());
        assertEquals(1, summary.criticalOpen());
        assertEquals(2, summary.highOpen());
        assertEquals(1, summary.mediumOpen());
        assertEquals(2, summary.lowOpen());
    }

    @Test
    void getSummary_resolvedFindings_doNotReduceScore() {
        when(securityFindingRepository.findAll()).thenReturn(List.of(
                finding("RESOLVED", "CRITICAL"),
                finding("RESOLVED", "HIGH"),
                finding("OPEN", "CRITICAL"),
                finding("OPEN", "MEDIUM"),
                finding("RESOLVED", "LOW")
        ));

        DashboardSummary summary = dashboardSummaryService.getSummary();

        assertEquals(100 - (25 * 1) - (8 * 1), summary.securityScore());
        assertEquals(2, summary.openFindings());
        assertEquals(3, summary.resolvedFindings());
    }

    @Test
    void getSummary_neverDropsBelowZero() {
        when(securityFindingRepository.findAll()).thenReturn(List.of(
                finding("OPEN", "CRITICAL"),
                finding("OPEN", "CRITICAL"),
                finding("OPEN", "CRITICAL"),
                finding("OPEN", "CRITICAL"),
                finding("OPEN", "HIGH"),
                finding("OPEN", "HIGH"),
                finding("OPEN", "MEDIUM"),
                finding("OPEN", "LOW")
        ));

        DashboardSummary summary = dashboardSummaryService.getSummary();

        assertEquals(0, summary.securityScore());
    }

    private SecurityFindingEntity finding(String status, String severity) {
        SecurityFindingEntity entity = BeanUtils.instantiateClass(SecurityFindingEntity.class);
        entity.setStatus(status);
        entity.setSeverity(severity);
        return entity;
    }
}
