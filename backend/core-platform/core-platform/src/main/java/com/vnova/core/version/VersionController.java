package com.vnova.core.version;

import com.vnova.core.bootstrap.CoreStartupOrchestrator;
import com.vnova.core.bootstrap.ReadinessService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Read-only API exposing runtime version and service identity metadata.
 */
@RestController
@RequestMapping("/api/system")
public class VersionController {

    private final VersionService versionService;
    private final ReadinessService readinessService;
    private final CoreStartupOrchestrator startupOrchestrator;

    public VersionController(VersionService versionService,
            ReadinessService readinessService,
            CoreStartupOrchestrator startupOrchestrator) {
        this.versionService = versionService;
        this.readinessService = readinessService;
        this.startupOrchestrator = startupOrchestrator;
    }

    @GetMapping("/version")
    public ResponseEntity<VersionInfo> getVersion() {
        return ResponseEntity.ok(versionService.getVersionInfo());
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getSystemStatus() {
        String bootInstanceId = startupOrchestrator.getBootInstanceId();
        ServiceIdentity identity = versionService.getServiceIdentity(bootInstanceId);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("status", readinessService.isReady() ? "UP" : "STARTING");
        payload.put("serviceIdentity", identity);
        payload.put("timestamp", Instant.now().toString());

        return ResponseEntity.ok(payload);
    }
}
