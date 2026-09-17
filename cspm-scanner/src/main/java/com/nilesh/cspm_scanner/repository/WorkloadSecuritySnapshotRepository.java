package com.nilesh.cspm_scanner.repository;

import com.nilesh.cspm_scanner.entity.WorkloadSecuritySnapshotEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.time.Instant;
import java.util.UUID;

public interface WorkloadSecuritySnapshotRepository extends JpaRepository<WorkloadSecuritySnapshotEntity, UUID> {

    List<WorkloadSecuritySnapshotEntity> findAllByOrderByObservedAtDesc();

        List<WorkloadSecuritySnapshotEntity> findByNamespaceAndWorkloadKeyOrderByObservedAtDesc(
            String namespace, String workloadKey, Pageable pageable);

    Optional<WorkloadSecuritySnapshotEntity> findTopByNamespaceAndWorkloadKeyAndObservedAtBeforeOrderByObservedAtDesc(
            String namespace, String workloadKey, Instant observedAt);
}