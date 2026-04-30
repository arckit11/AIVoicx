package com.vnova.core.execution.controller;

import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.authorization.ReactiveRequestContext;
import com.vnova.core.authorization.ReactiveTenantContext;
import com.vnova.core.execution.dto.ActionExecutionRequest;
import com.vnova.core.commerce.execution.ExecutionService;
import com.vnova.core.authorization.RequestContext;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;

/**
 * Core API endpoint to route action execution requests to the configured ExecutionService.
 * This controller never calls tenant systems directly; it delegates to ExecutionService.
 */
@RestController
@RequestMapping("/api/core/execution")
public class ActionExecutionController {

    private final ExecutionService executionService;

    public ActionExecutionController(ExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/execute-action")
    public Mono<ResponseEntity<ApiResponse<Map<String, Object>>>> executeAction(
            @Valid @RequestBody ActionExecutionRequest request) {

        Mono<String> tenantMono = ReactiveTenantContext.getTenantId();

        Mono<String> sessionMono = ReactiveRequestContext.get()
                .map(RequestContext::sessionId)
                .switchIfEmpty(Mono.justOrEmpty(request.sessionId()));

        return tenantMono.flatMap(tenantId -> sessionMono.flatMap(sessionId -> {
            String action = request.action() == null ? "" : request.action().toUpperCase();
            Mono<Map<String, Object>> result;

            switch (action) {
                case "ADD_TO_CART":
                    result = executionService.addToCart(tenantId, sessionId, request.payload());
                    break;
                case "REMOVE_FROM_CART":
                    result = executionService.removeFromCart(tenantId, sessionId, request.payload());
                    break;
                case "CHECKOUT":
                    result = executionService.checkout(tenantId, sessionId, request.payload());
                    break;
                    default:
                        return Mono.just(ResponseEntity.badRequest().body(
                            ApiResponse.error(new com.vnova.core.api.dto.ErrorResponse("unsupported_action",
                                "Unsupported action: " + request.action()), UUID.randomUUID())));
            }

            return result.map(r -> ResponseEntity.ok(ApiResponse.success(r, UUID.randomUUID())));
        }));
    }
}
