package com.nilesh.cspm_scanner.repository;

import com.nilesh.cspm_scanner.entity.SecurityRegressionEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SecurityRegressionEventRepository extends JpaRepository<SecurityRegressionEventEntity, UUID> {

    List<SecurityRegressionEventEntity> findAllByOrderByDetectedAtDesc();
}