package com.nilesh.cspm_scanner.repository;

import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SecurityFindingRepository extends JpaRepository<SecurityFindingEntity, UUID> {

    Optional<SecurityFindingEntity> findByFingerprint(String fingerprint);

    List<SecurityFindingEntity> findByOrderByLastObservedAtDesc();

    List<SecurityFindingEntity> findByRuleIdAndStatus(String ruleId, String status);

    List<SecurityFindingEntity> findByStatus(String status);
}
