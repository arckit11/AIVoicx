package com.vnova.core.controller;

import com.vnova.core.bootstrap.CoreStartupOrchestrator;
import com.vnova.core.config.CorePlatformProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final CorePlatformProperties properties;
    private final CoreStartupOrchestrator startupOrchestrator;

    @Value("${spring.profiles.active:default}")
    private String environment;

    public HealthController(CorePlatformProperties properties,
            CoreStartupOrchestrator startupOrchestrator) {
        this.properties = properties;
        this.startupOrchestrator = startupOrchestrator;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        String status = startupOrchestrator.isSystemReady() ? "UP" : "STARTING";
        return ResponseEntity.ok(Map.of(
                "status", status,
                "serviceName", properties.getName(),
                "version", properties.getVersion(),
                "environment", environment,
                "timestamp", Instant.now().toString()));
    }

    @GetMapping("/live")
    public ResponseEntity<Map<String, Object>> live() {
        return ResponseEntity.ok(Map.of(
                "status", "ALIVE",
                "timestamp", Instant.now().toString()));
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, Object>> ready() {
        String status = startupOrchestrator.isSystemReady() ? "UP" : "NOT_READY";
        return ResponseEntity.ok(Map.of(
                "status", status,
                "timestamp", Instant.now().toString()));
    }
}
