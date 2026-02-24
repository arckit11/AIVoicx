package com.vnova.core.controller;

import com.vnova.core.api.dto.ReadinessResponse;
import com.vnova.core.application.ReadinessService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Internal controller for monitoring platform readiness.
 */
@RestController
@RequestMapping("/internal")
public class ReadinessController {

    private final ReadinessService readinessService;

    public ReadinessController(ReadinessService readinessService) {
        this.readinessService = readinessService;
    }

    /**
     * Endpoint for readiness probes.
     * 
     * @return 200 OK if ready, 503 SERVICE_UNAVAILABLE if not.
     */
    @GetMapping("/readiness")
    public Mono<ResponseEntity<ReadinessResponse>> getReadiness() {
        ReadinessResponse response = readinessService.checkReadiness();

        HttpStatus status = ReadinessResponse.READY.equals(response.status())
                ? HttpStatus.OK
                : HttpStatus.SERVICE_UNAVAILABLE;

        return Mono.just(ResponseEntity.status(status).body(response));
    }
}
