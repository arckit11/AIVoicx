package com.vnova.core.api;

import com.vnova.core.bootstrap.CoreStartupOrchestrator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final CoreStartupOrchestrator startupOrchestrator;

    @Value("${spring.application.name:core-platform}")
    private String serviceName;

    @Value("${app.version:1.0.0-SNAPSHOT}")
    private String version;

    @Value("${app.environment:default}")
    private String environment;

    public HealthController(CoreStartupOrchestrator startupOrchestrator) {
        this.startupOrchestrator = startupOrchestrator;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        String status = startupOrchestrator.isSystemReady() ? "UP" : "STARTING";

        return ResponseEntity.ok(Map.of(
                "status", status,
                "serviceName", serviceName,
                "version", version,
                "environment", environment,
                "timestamp", Instant.now().toString()));
    }
}
