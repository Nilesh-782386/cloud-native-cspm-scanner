package com.nilesh.cspm_scanner.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workload_security_snapshots")
public class WorkloadSecuritySnapshotEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String namespace;

    @Column(nullable = false)
    private String workloadKey;

    @Column(nullable = false)
    private Instant observedAt;

    @Column(nullable = false, length = 4000)
    private String ruleIdsSummary;

    @Column(nullable = false)
    private int openFindingCount;

    @Column(nullable = false)
    private int criticalCount;

    @Column(nullable = false)
    private int highCount;

    @Column(nullable = false)
    private int mediumCount;

    @Column(nullable = false)
    private int lowCount;

    @Column(nullable = false)
    private int riskScore;

    public WorkloadSecuritySnapshotEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public String getWorkloadKey() {
        return workloadKey;
    }

    public void setWorkloadKey(String workloadKey) {
        this.workloadKey = workloadKey;
    }

    public Instant getObservedAt() {
        return observedAt;
    }

    public void setObservedAt(Instant observedAt) {
        this.observedAt = observedAt;
    }

    public String getRuleIdsSummary() {
        return ruleIdsSummary;
    }

    public void setRuleIdsSummary(String ruleIdsSummary) {
        this.ruleIdsSummary = ruleIdsSummary;
    }

    public int getOpenFindingCount() {
        return openFindingCount;
    }

    public void setOpenFindingCount(int openFindingCount) {
        this.openFindingCount = openFindingCount;
    }

    public int getCriticalCount() {
        return criticalCount;
    }

    public void setCriticalCount(int criticalCount) {
        this.criticalCount = criticalCount;
    }

    public int getHighCount() {
        return highCount;
    }

    public void setHighCount(int highCount) {
        this.highCount = highCount;
    }

    public int getMediumCount() {
        return mediumCount;
    }

    public void setMediumCount(int mediumCount) {
        this.mediumCount = mediumCount;
    }

    public int getLowCount() {
        return lowCount;
    }

    public void setLowCount(int lowCount) {
        this.lowCount = lowCount;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(int riskScore) {
        this.riskScore = riskScore;
    }
}