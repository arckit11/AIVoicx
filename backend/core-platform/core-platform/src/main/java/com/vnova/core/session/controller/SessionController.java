package com.vnova.core.session.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.session.dto.CloseSessionRequest;
import com.vnova.core.session.dto.CloseSessionResponse;
import com.vnova.core.session.dto.CreateSessionRequest;
import com.vnova.core.session.dto.CreateSessionResponse;
import com.vnova.core.session.dto.GetSessionResponse;
import com.vnova.core.session.service.ConversationSessionService;

import jakarta.validation.Valid;
import reactor.core.publisher.Mono;

/**
 * REST controller for conversation session management.
 *
 * <p>Exposes the {@code POST /v1/sessions} endpoint for creating new
 * multi-turn conversation sessions. This endpoint is JWT-protected and
 * enforces multi-tenant isolation at the service layer.</p>
 *
 * <h3>Authentication</h3>
 * <p>Requires a valid Bearer JWT token. The tenant_id in the request body
 * is validated against the authenticated tenant from the JWT.</p>
 */
@RestController
@RequestMapping("/v1/sessions")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:5175", "http://localhost:5176", "http://localhost:5177", "http://localhost:3000"})
public class SessionController {

    private static final Logger log = LoggerFactory.getLogger(SessionController.class);

    private final ConversationSessionService sessionService;

    public SessionController(ConversationSessionService sessionService) {
        this.sessionService = sessionService;
    }

    /**
     * Creates a new conversation session.
     *
     * <p>Accepts a validated request body, delegates to the service layer for
     * tenant validation and persistence, and returns 201 Created on success.</p>
     *
     * @param request the validated session creation request
     * @return Mono of ResponseEntity containing the session response with HTTP 201
     */
    @PostMapping
    public Mono<ResponseEntity<CreateSessionResponse>> createSession(
            @Valid @RequestBody CreateSessionRequest request) {

        log.info("POST /v1/sessions — tenant_id={}, channel={}", request.tenantId(), request.channel());

        return sessionService.createSession(request)
                .map(response -> ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    /**
     * Retrieves an existing conversation session by its ID.
     *
     * <p>Requires a valid Bearer JWT. The service layer guarantees tenant
     * isolation by matching the session's tenant against the authenticated user.</p>
     *
     * @param sessionId the UUID of the session
     * @return Mono of ResponseEntity containing the session details with HTTP 200
     */
    @GetMapping("/{session_id}")
    public Mono<ResponseEntity<GetSessionResponse>> getSession(
            @PathVariable("session_id") String sessionId) {

        log.info("GET /v1/sessions/{} — Fetching session", sessionId);

        return sessionService.getSession(sessionId)
                .map(ResponseEntity::ok);
    }

    /**
     * Closes an existing conversation session.
     *
     * <p>Verifies the session exists, validates the requesting tenant against the
     * session's tenant, and updates the status to CLOSED with a timestamp.</p>
     *
     * @param sessionId the UUID of the session
     * @param request the request body containing an optional close reason
     * @return Mono of ResponseEntity containing the closed session details
     */
    @PostMapping("/{session_id}/close")
    public Mono<ResponseEntity<CloseSessionResponse>> closeSession(
            @PathVariable("session_id") String sessionId,
            @RequestBody(required = false) CloseSessionRequest request) {

        log.info("POST /v1/sessions/{}/close — Closing session", sessionId);

        CloseSessionRequest safeRequest = request != null ? request : new CloseSessionRequest(null);
        return sessionService.closeSession(sessionId, safeRequest)
                .map(ResponseEntity::ok);
    }
}
