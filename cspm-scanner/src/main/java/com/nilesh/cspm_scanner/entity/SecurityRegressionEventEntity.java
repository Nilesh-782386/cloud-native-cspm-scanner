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
@Table(name = "security_regression_events")
public class SecurityRegressionEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String namespace;

    @Column(nullable = false)
    private String workloadKey;

    @Column(nullable = false)
    private Instant detectedAt;

    @Column(nullable = false)
    private UUID previousSnapshotId;

    @Column(nullable = false)
    private UUID currentSnapshotId;

    @Column(nullable = false)
    private Integer previousRiskScore;

    @Column(nullable = false)
    private Integer currentRiskScore;

    @Column(nullable = false)
    private Integer riskScoreDelta;

    @Column(nullable = false)
    private Integer previousOpenFindingCount;

    @Column(nullable = false)
    private Integer currentOpenFindingCount;

    @Column(nullable = false)
    private Integer newFindingsCount;

    @Column(nullable = false, length = 1000)
    private String message;

    public SecurityRegressionEventEntity() {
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

    public Instant getDetectedAt() {
        return detectedAt;
    }

    public void setDetectedAt(Instant detectedAt) {
        this.detectedAt = detectedAt;
    }

    public UUID getPreviousSnapshotId() {
        return previousSnapshotId;
    }

    public void setPreviousSnapshotId(UUID previousSnapshotId) {
        this.previousSnapshotId = previousSnapshotId;
    }

    public UUID getCurrentSnapshotId() {
        return currentSnapshotId;
    }

    public void setCurrentSnapshotId(UUID currentSnapshotId) {
        this.currentSnapshotId = currentSnapshotId;
    }

    public Integer getPreviousRiskScore() {
        return previousRiskScore;
    }

    public void setPreviousRiskScore(Integer previousRiskScore) {
        this.previousRiskScore = previousRiskScore;
    }

    public Integer getCurrentRiskScore() {
        return currentRiskScore;
    }

    public void setCurrentRiskScore(Integer currentRiskScore) {
        this.currentRiskScore = currentRiskScore;
    }

    public Integer getRiskScoreDelta() {
        return riskScoreDelta;
    }

    public void setRiskScoreDelta(Integer riskScoreDelta) {
        this.riskScoreDelta = riskScoreDelta;
    }

    public Integer getPreviousOpenFindingCount() {
        return previousOpenFindingCount;
    }

    public void setPreviousOpenFindingCount(Integer previousOpenFindingCount) {
        this.previousOpenFindingCount = previousOpenFindingCount;
    }

    public Integer getCurrentOpenFindingCount() {
        return currentOpenFindingCount;
    }

    public void setCurrentOpenFindingCount(Integer currentOpenFindingCount) {
        this.currentOpenFindingCount = currentOpenFindingCount;
    }

    public Integer getNewFindingsCount() {
        return newFindingsCount;
    }

    public void setNewFindingsCount(Integer newFindingsCount) {
        this.newFindingsCount = newFindingsCount;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}