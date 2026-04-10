package com.vnova.core.turn.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.turn.dto.CreateTurnRequest;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.service.TurnService;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

/**
 * REST API Controller for handling conversation turns.
 */
@RestController
@RequestMapping("/v1/turns")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:5175", "http://localhost:5176", "http://localhost:5177", "http://localhost:3000"})
public class TurnController {

    private final TurnService turnService;

    public TurnController(TurnService turnService) {
        this.turnService = turnService;
    }

    /**
     * Endpoint to accept a new user input turn.
     *
     * @param request the structured JSON payload containing the turn
     * @return 202 Accepted with a structured response confirming receipt
     */
    @PostMapping
    public Mono<ResponseEntity<ApiResponse<TurnResponse>>> createTurn(
            @org.springframework.web.bind.annotation.RequestHeader(value = "X-Correlation-ID", required = false) java.util.UUID correlationIdHeader,
            @Valid @RequestBody CreateTurnRequest request) {

        java.util.UUID correlationId = correlationIdHeader != null ? correlationIdHeader : java.util.UUID.randomUUID();

        return turnService.processTurn(request, correlationId)
                .map(response -> ResponseEntity.accepted().body(ApiResponse.success(response, correlationId)));
    }
}
