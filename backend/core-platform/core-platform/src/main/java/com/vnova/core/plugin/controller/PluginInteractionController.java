package com.vnova.core.plugin.controller;

import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.plugin.PluginExecutorService;
import com.vnova.core.plugin.dto.PluginInvokeRequest;
import com.vnova.core.authorization.ReactiveTenantContext;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

/**
 * REST API for explicitly invoking Plugin Actions bound by Tenant boundaries.
 */
@RestController
@RequestMapping("/v1/plugins")
public class PluginInteractionController {

    private final PluginExecutorService pluginExecutorService;

    public PluginInteractionController(PluginExecutorService pluginExecutorService) {
        this.pluginExecutorService = pluginExecutorService;
    }

    /**
     * Synchronously executes a plugin command through the global PluginExecutor pipeline.
     */
    @PostMapping("/invoke")
    public Mono<ResponseEntity<ApiResponse<PluginResponse>>> invokePlugin(
            @Valid @RequestBody PluginInvokeRequest request) {

        return ReactiveTenantContext.getTenantId()
                .map(tenantId -> {
                    // Normalize tracing IDs and construct the rigid backend contract
                    String correlationId = request.correlationId() != null && !request.correlationId().isBlank()
                            ? request.correlationId()
                            : UUID.randomUUID().toString();

                    PluginCommand command = new PluginCommand(
                            request.action(),
                            request.payload(),
                            request.sessionId(),
                            tenantId.toString(),
                            correlationId,
                            Instant.now()
                    );

                    // Execute synchronously using the PluginExecutor pipeline
                    PluginResponse response = pluginExecutorService.execute(command);
                    return ResponseEntity.ok(ApiResponse.success(response, UUID.fromString(correlationId)));
                });
    }
}
