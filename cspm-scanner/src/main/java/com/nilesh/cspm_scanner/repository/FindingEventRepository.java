package com.nilesh.cspm_scanner.repository;

import com.nilesh.cspm_scanner.entity.FindingEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FindingEventRepository extends JpaRepository<FindingEventEntity, UUID> {

    List<FindingEventEntity> findTop20ByOrderByOccurredAtDesc();
}
