package com.vnova.core.controller;

import com.vnova.core.bootstrap.ReadinessService;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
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
    private final PlatformProperties platformProperties;
    private final ReadinessService readinessService;

    public HealthController(CorePlatformProperties properties,
            PlatformProperties platformProperties,
            ReadinessService readinessService) {
        this.properties = properties;
        this.platformProperties = platformProperties;
        this.readinessService = readinessService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        String status = readinessService.isReady() ? "UP" : "STARTING";
        return ResponseEntity.ok(Map.of(
                "status", status,
                "serviceName", properties.getName(),
                "version", properties.getVersion(),
                "environment", platformProperties.getEnvironment(),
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
        String status = readinessService.isReady() ? "UP" : "NOT_READY";
        return ResponseEntity.ok(Map.of("status", status));
    }
}
