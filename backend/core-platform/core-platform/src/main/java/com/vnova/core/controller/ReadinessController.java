package com.vnova.core.controller;

import com.vnova.core.api.dto.ReadinessResponse;
import com.vnova.core.bootstrap.BootContext;
import com.vnova.core.bootstrap.ReadinessService;
import com.vnova.core.version.VersionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Internal controller for monitoring platform readiness.
 */
@RestController
@RequestMapping("/internal")
public class ReadinessController {

    private final ReadinessService readinessService;
    private final VersionService versionService;

    public ReadinessController(ReadinessService readinessService, VersionService versionService) {
        this.readinessService = readinessService;
        this.versionService = versionService;
    }

    /**
     * Endpoint for readiness probes.
     * 
     * @return 200 OK if ready, 503 SERVICE_UNAVAILABLE if not.
     */
    @GetMapping("/readiness")
    public Mono<ResponseEntity<ReadinessResponse>> getReadiness() {
        boolean ready = readinessService.isReady();

        ReadinessResponse response = new ReadinessResponse(
                ready ? ReadinessResponse.READY : ReadinessResponse.NOT_READY,
                versionService.getVersionInfo().version(),
                Instant.now(),
                BootContext.getBootId(),
                ready ? null : "Platform modules not fully initialized");

        HttpStatus status = ready ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE;

        return Mono.just(ResponseEntity.status(status).body(response));
    }
}
