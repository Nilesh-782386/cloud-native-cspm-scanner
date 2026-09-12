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
@Table(name = "scan_runs")
public class ScanRunEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private Instant startedAt;

    @Column(nullable = false)
    private Instant completedAt;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private int findingsDetected;

    @Column(nullable = false)
    private int findingsOpened;

    @Column(nullable = false)
    private int findingsResolved;

    protected ScanRunEntity() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getFindingsDetected() {
        return findingsDetected;
    }

    public void setFindingsDetected(int findingsDetected) {
        this.findingsDetected = findingsDetected;
    }

    public int getFindingsOpened() {
        return findingsOpened;
    }

    public void setFindingsOpened(int findingsOpened) {
        this.findingsOpened = findingsOpened;
    }

    public int getFindingsResolved() {
        return findingsResolved;
    }

    public void setFindingsResolved(int findingsResolved) {
        this.findingsResolved = findingsResolved;
    }
}
