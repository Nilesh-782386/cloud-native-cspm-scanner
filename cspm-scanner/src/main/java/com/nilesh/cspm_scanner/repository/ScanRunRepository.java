package com.nilesh.cspm_scanner.repository;

import com.nilesh.cspm_scanner.entity.ScanRunEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ScanRunRepository extends JpaRepository<ScanRunEntity, UUID> {

    List<ScanRunEntity> findTop20ByOrderByStartedAtDesc();
}
