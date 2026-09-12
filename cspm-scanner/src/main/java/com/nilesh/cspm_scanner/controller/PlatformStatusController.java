package com.nilesh.cspm_scanner.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class PlatformStatusController {

    @GetMapping("/api/platform/status")
    public Map<String, String> getPlatformStatus() {
        return Map.of(
                "platform", "Cloud-Native Security Posture Management",
                "environment", "Local Kubernetes Lab",
                "status", "Backend is running"
        );
    }
}