package com.vnova.core.session.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.authorization.ReactiveRequestContext;
import com.vnova.core.authorization.RequestContext;
import com.vnova.core.memory.entity.LegacyUserEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.LegacyUserRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.session.dto.CreateSessionRequest;
import com.vnova.core.session.dto.CreateSessionResponse;
import com.vnova.core.session.entity.ConversationSessionEntity;
import com.vnova.core.session.repository.ConversationSessionRepository;

import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class ConversationSessionServiceTest {

    @Test
    void createSessionPersistsConversationAndLegacySessionRecords() {
        ConversationSessionRepository conversationRepository = mock(ConversationSessionRepository.class);
        SessionRepository legacySessionRepository = mock(SessionRepository.class);
        LegacyUserRepository legacyUserRepository = mock(LegacyUserRepository.class);
        ConversationSessionService service = new ConversationSessionService(
                conversationRepository,
                legacySessionRepository,
                legacyUserRepository,
                new ObjectMapper());

        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(conversationRepository.save(any(ConversationSessionEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(legacyUserRepository.findById(userId)).thenReturn(Mono.empty());
        when(legacyUserRepository.save(any(LegacyUserEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(legacySessionRepository.findById(any(UUID.class))).thenReturn(Mono.empty());
        when(legacySessionRepository.save(any(SessionEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        CreateSessionRequest request = new CreateSessionRequest(
                tenantId.toString(),
                userId.toString(),
                "text",
                Map.of("source", "test"));

        Mono<CreateSessionResponse> result = service.createSession(request)
                .contextWrite(ReactiveRequestContext.set(new RequestContext(
                        userId.toString(),
                        tenantId.toString(),
                        List.of("USER"),
                        null,
                        UUID.randomUUID().toString())));

        StepVerifier.create(result)
                .assertNext(response -> {
                    assertNotNull(response.sessionId());
                    assertEquals(tenantId.toString(), response.tenantId());
                    assertEquals("ACTIVE", response.status());
                    assertNotNull(response.correlationId());
                    assertNotNull(response.createdAt());
                })
                .verifyComplete();

        ArgumentCaptor<ConversationSessionEntity> conversationCaptor =
                ArgumentCaptor.forClass(ConversationSessionEntity.class);
        ArgumentCaptor<LegacyUserEntity> userCaptor = ArgumentCaptor.forClass(LegacyUserEntity.class);
        ArgumentCaptor<SessionEntity> sessionCaptor = ArgumentCaptor.forClass(SessionEntity.class);

        verify(conversationRepository).save(conversationCaptor.capture());
        verify(legacyUserRepository).save(userCaptor.capture());
        verify(legacySessionRepository).save(sessionCaptor.capture());

        ConversationSessionEntity conversation = conversationCaptor.getValue();
        LegacyUserEntity legacyUser = userCaptor.getValue();
        SessionEntity legacySession = sessionCaptor.getValue();

        assertEquals(conversation.getSessionId(), legacySession.getId());
        assertEquals(conversation.getTenantId(), legacySession.getTenantId());
        assertEquals(userId, legacySession.getUserId());
        assertEquals(conversation.getSessionId().toString(), legacySession.getSessionIdValue());
        assertEquals(conversation.getCreatedAt(), legacySession.getStartedAt());
        assertEquals(conversation.getCreatedAt(), legacySession.getLastActiveAt());
        assertEquals(userId, legacyUser.getId());
        assertEquals(tenantId, legacyUser.getTenantId());
        assertEquals(userId.toString(), legacyUser.getExternalId());
    }

    @Test
    void createSessionSkipsLegacyInsertsWhenRecordsAlreadyExist() {
        ConversationSessionRepository conversationRepository = mock(ConversationSessionRepository.class);
        SessionRepository legacySessionRepository = mock(SessionRepository.class);
        LegacyUserRepository legacyUserRepository = mock(LegacyUserRepository.class);
        ConversationSessionService service = new ConversationSessionService(
                conversationRepository,
                legacySessionRepository,
                legacyUserRepository,
                new ObjectMapper());

        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        ConversationSessionEntity savedConversation = ConversationSessionEntity.create(
                sessionId,
                tenantId,
                userId.toString(),
                "voice",
                "ACTIVE",
                UUID.randomUUID(),
                io.r2dbc.postgresql.codec.Json.of("{}"));

        LegacyUserEntity existingUser = new LegacyUserEntity();
        existingUser.setId(userId);

        SessionEntity existingSession = new SessionEntity();
        existingSession.setId(sessionId);

        when(conversationRepository.save(any(ConversationSessionEntity.class))).thenReturn(Mono.just(savedConversation));
        when(legacyUserRepository.findById(userId)).thenReturn(Mono.just(existingUser));
        when(legacySessionRepository.findById(sessionId)).thenReturn(Mono.just(existingSession));

        CreateSessionRequest request = new CreateSessionRequest(
                tenantId.toString(),
                userId.toString(),
                "voice",
                Map.of());

        StepVerifier.create(service.createSession(request)
                        .contextWrite(ReactiveRequestContext.set(new RequestContext(
                                userId.toString(),
                                tenantId.toString(),
                                List.of("USER"),
                                null,
                                UUID.randomUUID().toString()))))
                .assertNext(response -> assertEquals(sessionId, response.sessionId()))
                .verifyComplete();

        verify(legacyUserRepository, never()).save(any(LegacyUserEntity.class));
        verify(legacySessionRepository, never()).save(any(SessionEntity.class));
    }
}
