package com.vnova.core.controller;

import com.vnova.core.bootstrap.ReadinessService;
import com.vnova.core.version.VersionInfo;
import com.vnova.core.version.VersionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final ReadinessService readinessService;
    private final VersionService versionService;

    public HealthController(ReadinessService readinessService, VersionService versionService) {
        this.readinessService = readinessService;
        this.versionService = versionService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        VersionInfo info = versionService.getVersionInfo();
        String status = readinessService.isReady() ? "UP" : "STARTING";

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", status);
        payload.put("serviceName", info.serviceName());
        payload.put("version", info.version());
        payload.put("buildVersion", info.buildVersion());
        payload.put("buildTime", info.buildTime());
        payload.put("commitHash", info.commitHash());
        payload.put("environment", info.environment());
        payload.put("startupTimestamp", info.startupTimestamp());
        payload.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(payload);
    }

    @GetMapping("/live")
    public ResponseEntity<Map<String, Object>> live() {
        return ResponseEntity.ok(Map.of(
                "status", "ALIVE",
                "timestamp", Instant.now().toString()));
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> ready() {
        String status = readinessService.isReady() ? "UP" : "NOT_READY";
        return ResponseEntity.ok(Map.of("status", status));
    }
}
