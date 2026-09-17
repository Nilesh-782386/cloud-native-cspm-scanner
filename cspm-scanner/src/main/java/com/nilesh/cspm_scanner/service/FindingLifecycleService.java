package com.nilesh.cspm_scanner.service;

import com.nilesh.cspm_scanner.entity.FindingEventEntity;
import com.nilesh.cspm_scanner.entity.SecurityFindingEntity;
import com.nilesh.cspm_scanner.model.SecurityFinding;
import com.nilesh.cspm_scanner.entity.ScanRunEntity;
import com.nilesh.cspm_scanner.repository.FindingEventRepository;
import com.nilesh.cspm_scanner.repository.ScanRunRepository;
import com.nilesh.cspm_scanner.repository.SecurityFindingRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class FindingLifecycleService {

    private static final String PRIVILEGED_CONTAINER_RULE_ID = "K8S-PSC-001";

    private final PrivilegedContainerScanService privilegedContainerScanService;
    private final AllowPrivilegeEscalationScanService allowPrivilegeEscalationScanService;
    private final RunAsRootScanService runAsRootScanService;
    private final HostNetworkScanService hostNetworkScanService;
    private final MissingResourceLimitsScanService missingResourceLimitsScanService;
    private final ClusterAdminServiceAccountScanService clusterAdminServiceAccountScanService;
    private final SecurityFindingRepository repository;
    private final FindingEventRepository findingEventRepository;
    private final ScanRunRepository scanRunRepository;
    private final WorkloadSecuritySnapshotService workloadSecuritySnapshotService;

    public FindingLifecycleService(
            PrivilegedContainerScanService privilegedContainerScanService,
            AllowPrivilegeEscalationScanService allowPrivilegeEscalationScanService,
            RunAsRootScanService runAsRootScanService,
            HostNetworkScanService hostNetworkScanService,
            MissingResourceLimitsScanService missingResourceLimitsScanService,
            ClusterAdminServiceAccountScanService clusterAdminServiceAccountScanService,
            SecurityFindingRepository repository,
            FindingEventRepository findingEventRepository,
            ScanRunRepository scanRunRepository,
            WorkloadSecuritySnapshotService workloadSecuritySnapshotService) {
        this.privilegedContainerScanService = privilegedContainerScanService;
        this.allowPrivilegeEscalationScanService = allowPrivilegeEscalationScanService;
        this.runAsRootScanService = runAsRootScanService;
        this.hostNetworkScanService = hostNetworkScanService;
        this.missingResourceLimitsScanService = missingResourceLimitsScanService;
        this.clusterAdminServiceAccountScanService = clusterAdminServiceAccountScanService;
        this.repository = repository;
        this.findingEventRepository = findingEventRepository;
        this.scanRunRepository = scanRunRepository;
        this.workloadSecuritySnapshotService = workloadSecuritySnapshotService;
    }

    public List<SecurityFindingEntity> runPrivilegedContainerScan() {
        Instant startedAt = Instant.now();
        ScanRunEntity scanRun = BeanUtils.instantiateClass(ScanRunEntity.class);
        scanRun.setStartedAt(startedAt);

        List<SecurityFinding> currentFindings = new ArrayList<>();
        currentFindings.addAll(privilegedContainerScanService.scan());
        currentFindings.addAll(allowPrivilegeEscalationScanService.scan());
        currentFindings.addAll(runAsRootScanService.scan());
        currentFindings.addAll(hostNetworkScanService.scan());
        currentFindings.addAll(missingResourceLimitsScanService.scan());
        currentFindings.addAll(clusterAdminServiceAccountScanService.scan());
        scanRun.setFindingsDetected(currentFindings.size());

        Instant now = Instant.now();
        Set<String> currentFingerprints = new HashSet<>();
        List<SecurityFindingEntity> changes = new ArrayList<>();
        List<FindingEventEntity> auditEvents = new ArrayList<>();
        int findingsOpened = 0;

        for (SecurityFinding finding : currentFindings) {
            String fingerprint = finding.ruleId()
                    + "|" + finding.namespace()
                    + "|" + finding.workloadKey()
                    + "|" + finding.containerName();
            currentFingerprints.add(fingerprint);

            Optional<SecurityFindingEntity> existingEntity = repository.findByFingerprint(fingerprint);
            SecurityFindingEntity entity = existingEntity
                    .orElseGet(() -> BeanUtils.instantiateClass(SecurityFindingEntity.class));

            if (existingEntity.isEmpty()) {
                findingsOpened++;
                auditEvents.add(createEvent(entity, fingerprint, finding.ruleId(), "OPENED",
                        "Finding opened for rule " + finding.ruleId() + " in " + finding.namespace() + "."));
            } else if ("RESOLVED".equals(entity.getStatus())) {
                findingsOpened++;
                auditEvents.add(createEvent(entity, fingerprint, finding.ruleId(), "REOPENED",
                        "Finding reopened for rule " + finding.ruleId() + " in " + finding.namespace() + "."));
            }

            entity.setFingerprint(fingerprint);
            entity.setRuleId(finding.ruleId());
            entity.setSeverity(finding.severity());
            entity.setNamespace(finding.namespace());
            entity.setPodName(finding.podName());
            entity.setContainerName(finding.containerName());
            entity.setEvidence(finding.evidence());
            entity.setRecommendation(finding.recommendation());
            entity.setWorkloadKey(finding.workloadKey());
            entity.setStatus("OPEN");
            entity.setLastObservedAt(now);
            entity.setResolvedAt(null);

            if (entity.getFirstDetectedAt() == null) {
                entity.setFirstDetectedAt(now);
            }

            changes.add(entity);
        }

        List<SecurityFindingEntity> openFindings = repository.findByStatus("OPEN");
        int findingsResolved = 0;

        for (SecurityFindingEntity entity : openFindings) {
            if (!currentFingerprints.contains(entity.getFingerprint())) {
                entity.setStatus("RESOLVED");
                entity.setResolvedAt(now);
                findingsResolved++;
                auditEvents.add(createEvent(entity, entity.getFingerprint(), entity.getRuleId(), "RESOLVED",
                        "Finding resolved for rule " + entity.getRuleId() + " in " + entity.getNamespace() + "."));
                changes.add(entity);
            }
        }

        repository.saveAll(changes);
        if (!auditEvents.isEmpty()) {
            findingEventRepository.saveAll(auditEvents);
        }

        scanRun.setFindingsOpened(findingsOpened);
        scanRun.setFindingsResolved(findingsResolved);
        scanRun.setCompletedAt(Instant.now());
        scanRun.setStatus("COMPLETED");
        scanRunRepository.save(scanRun);
        workloadSecuritySnapshotService.saveSnapshots(currentFindings, scanRun.getCompletedAt());

        return repository.findByOrderByLastObservedAtDesc();
    }

    public List<SecurityFindingEntity> getAllFindings() {
        return repository.findByOrderByLastObservedAtDesc();
    }

    private FindingEventEntity createEvent(SecurityFindingEntity entity, String fingerprint, String ruleId,
                                          String eventType, String message) {
        FindingEventEntity event = new FindingEventEntity();
        event.setFingerprint(fingerprint);
        event.setRuleId(ruleId);
        event.setEventType(eventType);
        event.setOccurredAt(Instant.now());
        event.setMessage(message);
        return event;
    }
}
