package com.nilesh.cspm_scanner.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ScheduledScanService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledScanService.class);

    private final FindingLifecycleService findingLifecycleService;

    public ScheduledScanService(FindingLifecycleService findingLifecycleService) {
        this.findingLifecycleService = findingLifecycleService;
    }

    @Scheduled(
            fixedDelayString = "${cspm.scan.fixed-delay-ms:300000}",
            initialDelayString = "${cspm.scan.initial-delay-ms:30000}"
    )
    public void runScheduledScan() {
        try {
            findingLifecycleService.runPrivilegedContainerScan();
        } catch (RuntimeException ex) {
            log.warn("Scheduled CSPM scan failed; Kubernetes may be temporarily unavailable.", ex);
        }
    }
}
