package com.vnova.core.session.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.authorization.ReactiveRequestContext;
import com.vnova.core.authorization.RequestContext;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import com.vnova.core.memory.entity.LegacyUserEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.LegacyUserRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.session.dto.CloseSessionRequest;
import com.vnova.core.session.dto.CloseSessionResponse;
import com.vnova.core.session.dto.CreateSessionRequest;
import com.vnova.core.session.dto.CreateSessionResponse;
import com.vnova.core.session.dto.GetSessionResponse;
import com.vnova.core.session.entity.ConversationSessionEntity;
import com.vnova.core.session.repository.ConversationSessionRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import io.r2dbc.postgresql.codec.Json;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/**
 * Service layer for conversation session management.
 *
 * <p>Handles session creation with:
 * <ul>
 *   <li>UUID generation for session_id and correlation_id</li>
 *   <li>Multi-tenant isolation — validated against the authenticated JWT tenant</li>
 *   <li>Metadata serialization to JSON for JSONB storage</li>
 *   <li>Structured logging of session_id, tenant_id, correlation_id</li>
 * </ul>
 * </p>
 */
@Service
public class ConversationSessionService {

    private static final Logger log = LoggerFactory.getLogger(ConversationSessionService.class);
    private static final String SESSION_STATUS_ACTIVE = "ACTIVE";

    private final ConversationSessionRepository repository;
    private final SessionRepository legacySessionRepository;
    private final LegacyUserRepository legacyUserRepository;
    private final ObjectMapper objectMapper;

    public ConversationSessionService(ConversationSessionRepository repository,
                                       SessionRepository legacySessionRepository,
                                       LegacyUserRepository legacyUserRepository,
                                       ObjectMapper objectMapper) {
        this.repository = repository;
        this.legacySessionRepository = legacySessionRepository;
        this.legacyUserRepository = legacyUserRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Creates a new conversation session.
     *
     * <p>Retrieves the authenticated tenant from the reactive context and validates
     * it matches the tenant_id in the request body. Generates unique session_id and
     * correlation_id, persists the session, and returns the response DTO.</p>
     *
     * @param request the session creation request
     * @return a Mono emitting the created session response
     * @throws CoreException if tenant isolation is violated or persistence fails
     */
    public Mono<CreateSessionResponse> createSession(CreateSessionRequest request) {
        return resolveRequestContext()
                .flatMap(ctx -> {
                    // ── Tenant isolation enforcement ────────────────────
                    validateTenantIsolation(ctx, request.tenantId());

                    UUID sessionId = UUID.randomUUID();
                    UUID correlationId = UUID.randomUUID();
                    UUID tenantUuid = UUID.fromString(request.tenantId());

                    String metadataJson = serializeMetadata(request.metadata());
                    Json metadata = Json.of(metadataJson);

                    ConversationSessionEntity entity = ConversationSessionEntity.create(
                            sessionId,
                            tenantUuid,
                            request.userId(),
                            request.channel(),
                            SESSION_STATUS_ACTIVE,
                            correlationId,
                            metadata
                    );

                    log.info("[session_id={} tenant_id={} correlation_id={}] Creating conversation session",
                            sessionId, request.tenantId(), correlationId);

                    return repository.save(entity)
                            .contextWrite(ReactiveRequestContext.set(ctx))
                            .flatMap(this::ensureLegacySessionExists)
                            .map(saved -> new CreateSessionResponse(
                                    saved.getSessionId(),
                                    saved.getTenantId().toString(),
                                    saved.getCreatedAt(),
                                    saved.getCorrelationId(),
                                    saved.getStatus()
                            ))
                            .doOnSuccess(resp -> log.info(
                                    "[session_id={} tenant_id={} correlation_id={}] Session created successfully",
                                    resp.sessionId(), resp.tenantId(), resp.correlationId()))
                            .onErrorResume(e -> {
                                if (e instanceof CoreException) {
                                    return Mono.error(e);
                                }
                                log.error("[tenant_id={} correlation_id={}] Failed to create session: {}",
                                        request.tenantId(), correlationId, e.getMessage(), e);
                                return Mono.error(new CoreException(
                                        ErrorCodes.SESSION_CREATION_FAILED,
                                        "Failed to create conversation session",
                                        HttpStatus.INTERNAL_SERVER_ERROR, e));
                            });
                });
    }

    /**
     * Retrieves an existing conversation session by its ID.
     *
     * <p>Validates the ID format, queries by session_id, and then verifies that
     * the requesting tenant matches the session's tenant_id to prevent unauthorized
     * cross-tenant access. Returns 404 if not found and 403 upon tenant mismatch.</p>
     *
     * @param sessionIdString the string representation of the session UUID
     * @return a Mono emitting the retrieved session response
     * @throws CoreException if session is not found, UUID is invalid, or tenant mismatch
     */
    public Mono<GetSessionResponse> getSession(String sessionIdString) {
        return resolveRequestContext()
                .flatMap(ctx -> {
                    UUID sessionId;
                    try {
                        sessionId = UUID.fromString(sessionIdString);
                    } catch (IllegalArgumentException e) {
                        return Mono.error(new CoreException(
                                ErrorCodes.VALIDATION_FAILED,
                                "Invalid session_id format. Must be a UUID.",
                                HttpStatus.BAD_REQUEST));
                    }

                    return repository.findById(sessionId)
                            .contextWrite(ReactiveRequestContext.set(ctx))
                            .switchIfEmpty(Mono.defer(() -> {
                                log.warn("[session_id={}] Session not found", sessionId);
                                return Mono.error(new CoreException(
                                        ErrorCodes.NOT_FOUND,
                                        "Session not found",
                                        HttpStatus.NOT_FOUND));
                            }))
                            .flatMap(entity -> {
                                // ── Tenant isolation enforcement for reads ──
                                if (!entity.getTenantId().toString().equals(ctx.tenantId())) {
                                    log.warn("[session_id={} tenant_id={} authenticated_tenant={}] Tenant mismatch on session read",
                                            sessionId, entity.getTenantId(), ctx.tenantId());
                                    return Mono.error(new CoreException(
                                            ErrorCodes.TENANT_MISMATCH,
                                            "Access denied. Session belongs to a different tenant.",
                                            HttpStatus.FORBIDDEN));
                                }

                                log.info("[session_id={} tenant_id={} correlation_id={}] Session retrieved successfully",
                                        sessionId, entity.getTenantId(), entity.getCorrelationId());

                                String metadataJson = entity.getMetadata() != null
                                        ? entity.getMetadata().asString()
                                        : null;
                                Map<String, Object> metadata = deserializeMetadata(metadataJson);

                                return Mono.just(new GetSessionResponse(
                                        entity.getSessionId(),
                                        entity.getTenantId().toString(),
                                        entity.getUserId(),
                                        entity.getChannel(),
                                        entity.getStatus(),
                                        metadata,
                                        entity.getCorrelationId(),
                                        entity.getCreatedAt(),
                                        entity.getUpdatedAt()
                                ));
                            });
                });
    }

    /**
     * Closes an existing conversation session.
     *
     * <p>Validates the session exists and belongs to the requesting tenant.
     * If already closed, throws 409 Conflict. If not found, throws 404.</p>
     *
     * @param sessionIdString the string representation of the session UUID
     * @param request the close session request containing an optional reason
     * @return a Mono emitting the closed session response
     * @throws CoreException if not found, unauthorized, or already closed
     */
    public Mono<CloseSessionResponse> closeSession(String sessionIdString, CloseSessionRequest request) {
        return resolveRequestContext()
                .flatMap(ctx -> {
                    UUID sessionId;
                    try {
                        sessionId = UUID.fromString(sessionIdString);
                    } catch (IllegalArgumentException e) {
                        return Mono.error(new CoreException(
                                ErrorCodes.VALIDATION_FAILED,
                                "Invalid session_id format. Must be a UUID.",
                                HttpStatus.BAD_REQUEST));
                    }

                    return repository.findById(sessionId)
                            .contextWrite(ReactiveRequestContext.set(ctx))
                            .switchIfEmpty(Mono.defer(() -> {
                                log.warn("[session_id={}] Session not found for closing", sessionId);
                                return Mono.error(new CoreException(
                                        ErrorCodes.NOT_FOUND,
                                        "Session not found",
                                        HttpStatus.NOT_FOUND));
                            }))
                            .flatMap(entity -> {
                                // ── Tenant isolation enforcement ──
                                if (!entity.getTenantId().toString().equals(ctx.tenantId())) {
                                    log.warn("[session_id={} tenant_id={} authenticated_tenant={}] Tenant mismatch on session close",
                                            sessionId, entity.getTenantId(), ctx.tenantId());
                                    return Mono.error(new CoreException(
                                            ErrorCodes.TENANT_MISMATCH,
                                            "Access denied. Session belongs to a different tenant.",
                                            HttpStatus.FORBIDDEN));
                                }

                                if ("CLOSED".equals(entity.getStatus())) {
                                    log.warn("[session_id={}] Session already closed", sessionId);
                                    return Mono.error(new CoreException(
                                            ErrorCodes.SESSION_ALREADY_CLOSED,
                                            "Session is already closed",
                                            HttpStatus.CONFLICT));
                                }

                                String reason = request.reason() != null && !request.reason().isBlank()
                                        ? request.reason() : "USER_ENDED";

                                entity.setStatus("CLOSED");
                                entity.setClosedAt(Instant.now());
                                entity.setCloseReason(reason);
                                entity.setUpdatedAt(Instant.now());

                                log.info("[session_id={} tenant_id={} correlation_id={} reason={}] Closing session",
                                        sessionId, entity.getTenantId(), entity.getCorrelationId(), reason);

                                return repository.save(entity)
                                        .contextWrite(ReactiveRequestContext.set(ctx))
                                        .map(saved -> new CloseSessionResponse(
                                                saved.getSessionId(),
                                                saved.getStatus(),
                                                saved.getClosedAt(),
                                                saved.getCloseReason()
                                        ));
                            });
                });
    }

    /**
     * Validates that the tenant_id in the request body matches the authenticated
     * tenant from the JWT. This prevents cross-tenant session creation.
     */
    private void validateTenantIsolation(RequestContext ctx, String requestTenantId) {
        if (!ctx.tenantId().equals(requestTenantId)) {
            log.warn("[tenant_id={} authenticated_tenant={}] Tenant isolation violation: "
                            + "request tenant does not match authenticated tenant",
                    requestTenantId, ctx.tenantId());
            throw new CoreException(
                    ErrorCodes.TENANT_MISMATCH,
                    "Tenant ID in request body does not match authenticated tenant",
                    HttpStatus.FORBIDDEN);
        }
    }

    /**
     * Serializes the metadata map to a JSON string for JSONB storage.
     * Returns an empty JSON object if metadata is null.
     */
    private String serializeMetadata(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return "{}";
        }
        try {
            return objectMapper.writeValueAsString(metadata);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize session metadata, defaulting to empty: {}", e.getMessage());
            return "{}";
        }
    }

    /**
     * Deserializes the JSONB metadata string back to a Map.
     * Returns an empty map if metadata is null, empty, or parsing fails.
     */
    private Map<String, Object> deserializeMetadata(String metadataJson) {
        if (metadataJson == null || metadataJson.isBlank() || "{}".equals(metadataJson.trim())) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(metadataJson, new TypeReference<Map<String, Object>>() {});
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize session metadata, returning empty map: {}", e.getMessage());
            return Map.of();
        }
    }

    private Mono<ConversationSessionEntity> ensureLegacySessionExists(ConversationSessionEntity conversationSession) {
        return ensureLegacyUserExists(conversationSession)
                .then(legacySessionRepository.findById(conversationSession.getSessionId()))
                .switchIfEmpty(Mono.defer(() -> {
                    SessionEntity legacySession = new SessionEntity();
                    Instant createdAt = conversationSession.getCreatedAt() != null
                            ? conversationSession.getCreatedAt()
                            : Instant.now();
                    legacySession.setId(conversationSession.getSessionId());
                    legacySession.setTenantId(conversationSession.getTenantId());
                    legacySession.setUserId(parseUserId(conversationSession.getUserId()));
                    legacySession.setStartedAt(createdAt);
                    legacySession.setLastActiveAt(createdAt);
                    legacySession.setCreatedAt(createdAt);
                    legacySession.setUpdatedAt(conversationSession.getUpdatedAt() != null
                            ? conversationSession.getUpdatedAt()
                            : createdAt);
                    legacySession.markNew();
                    return legacySessionRepository.save(legacySession);
                }))
                .thenReturn(conversationSession);
    }

    private Mono<Void> ensureLegacyUserExists(ConversationSessionEntity conversationSession) {
        UUID userId = parseUserId(conversationSession.getUserId());
        return legacyUserRepository.findById(userId)
                .switchIfEmpty(Mono.defer(() -> {
                    Instant createdAt = conversationSession.getCreatedAt() != null
                            ? conversationSession.getCreatedAt()
                            : Instant.now();
                    LegacyUserEntity legacyUser = new LegacyUserEntity();
                    legacyUser.setId(userId);
                    legacyUser.setTenantId(conversationSession.getTenantId());
                    legacyUser.setExternalId(userId.toString());
                    legacyUser.setDisplayName("conversation-session-user");
                    legacyUser.setCreatedAt(createdAt);
                    legacyUser.setUpdatedAt(conversationSession.getUpdatedAt() != null
                            ? conversationSession.getUpdatedAt()
                            : createdAt);
                    legacyUser.markNew();
                    return legacyUserRepository.save(legacyUser);
                }))
                .then();
    }

    private UUID parseUserId(String userId) {
        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException ex) {
            UUID fallbackUserId = UUID.nameUUIDFromBytes(("conversation-session-user:" + userId)
                    .getBytes(StandardCharsets.UTF_8));
            log.warn("Conversation session user_id is not a UUID. Falling back to deterministic UUID mapping. original_user_id={} fallback_user_id={}",
                    userId, fallbackUserId);
            return fallbackUserId;
        }
    }

    private Mono<RequestContext> resolveRequestContext() {
        return ReactiveRequestContext.get()
                .switchIfEmpty(
                        ReactiveSecurityContextHolder.getContext()
                                .flatMap(securityContext -> {
                                    if (securityContext.getAuthentication() == null) {
                                        return Mono.empty();
                                    }

                                    Object details = securityContext.getAuthentication().getDetails();
                                    if (details instanceof RequestContext requestContext) {
                                        return Mono.just(requestContext);
                                    }

                                    String tenantId = securityContext.getAuthentication().getName();
                                    if (tenantId == null || tenantId.isBlank()) {
                                        return Mono.empty();
                                    }

                                    String userId = null;
                                    Object principal = securityContext.getAuthentication().getPrincipal();
                                    if (principal instanceof UserDetails userDetails) {
                                        userId = userDetails.getUsername();
                                    } else if (principal instanceof String principalText && !principalText.isBlank()) {
                                        userId = principalText;
                                    }

                                    return Mono.just(new RequestContext(
                                            userId,
                                            tenantId,
                                            securityContext.getAuthentication().getAuthorities().stream()
                                                    .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                                                    .toList(),
                                            "session-" + UUID.randomUUID().toString().substring(0, 8),
                                            UUID.randomUUID().toString()));
                                }))
                .switchIfEmpty(Mono.error(new CoreException(
                        ErrorCodes.UNAUTHORIZED,
                        "Authentication context is missing. A valid JWT is required.",
                        HttpStatus.UNAUTHORIZED)));
    }
}
