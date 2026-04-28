package com.vnova.core.plugin.controller;

import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.authorization.ReactiveTenantContext;
import com.vnova.core.plugin.PluginExecutorService;
import com.vnova.core.plugin.dto.PluginInvokeRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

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
     * Reactively executes a plugin command through the global PluginExecutor pipeline.
     */
    @PostMapping("/invoke")
    public Mono<ResponseEntity<ApiResponse<PluginResponse>>> invokePlugin(
            @Valid @RequestBody PluginInvokeRequest request) {

        return ReactiveTenantContext.getTenantId()
                .flatMap(tenantId -> {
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

                    return pluginExecutorService.executeReactive(command)
                            .map(response -> ResponseEntity.ok(
                                    ApiResponse.success(response, UUID.fromString(correlationId))));
                });
    }
}
