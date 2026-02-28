package com.vnova.core.memory.service;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.exception.TenantAccessDeniedException;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.repository.ConversationRepository;
import com.vnova.core.memory.repository.MemoryRepository;
import com.vnova.core.memory.repository.SessionRepository;
import com.vnova.core.memory.strategy.ContextTruncationStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Integration tests for MemoryServiceImpl read operation validations.
 *
 * Tests verify that:
 * - All read operations validate tenant ownership
 * - Session ownership is checked before accessing data
 * - Conversation turns are validated to belong to correct session
 * - Memory snapshots are validated for tenant access
 * - No bulk reads bypass validation
 * - Defensive null checks prevent invalid data
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MemoryServiceImpl Read Operation Validation Tests")
class MemoryServiceImplReadValidationTest {

    @Mock
    private MemoryAccessValidator accessValidator;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private SessionRepository sessionRepository;
    @Mock
    private MemoryRepository memoryRepository;
    @Mock
    private SessionMemoryService sessionMemoryService;
    @Mock
    private MemoryAssembler memoryAssembler;
    @Mock
    private ContextTruncationStrategy truncationStrategy;

    private MemoryServiceImpl memoryService;

    @BeforeEach
    void setUp() {
        memoryService = new MemoryServiceImpl(
                accessValidator,
                conversationRepository,
                sessionRepository,
                memoryRepository,
                sessionMemoryService,
                memoryAssembler,
                truncationStrategy,
                20);
        when(sessionMemoryService.createSession(anyString(), anyString())).thenReturn(Mono.just(true));
        when(sessionMemoryService.refreshTtl(anyString())).thenReturn(Mono.just(true));
        TenantContextHolder.clear();
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    // ========== loadSnapshot Validation Tests ==========

    @Test
    @DisplayName("loadSnapshot should deny access when session tenant doesn't match")
    void testLoadSnapshot_SessionTenantMismatch() {
        // Arrange
        String sessionId = "session-123";
        String currentTenantId = "tenant-alice";
        String sessionTenantId = "tenant-bob";

        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(sessionTenantId);

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));
        when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId)))
                .thenReturn(Flux.empty());
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(anyString(), anyString()))
                .thenReturn(Mono.empty());

        doThrow(new TenantAccessDeniedException(sessionId, currentTenantId, sessionTenantId))
                .when(accessValidator).validateTenantAccessForSession(sessionId, sessionTenantId);

        // Act & Assert
        StepVerifier.create(memoryService.loadSnapshot(sessionId))
                .expectError(TenantAccessDeniedException.class)
                .verify();
    }

    @Test
    @DisplayName("loadSnapshot should validate all conversation turns ownership")
    void testLoadSnapshot_ValidateConversationTurnsOwnership() {
        // Arrange
        String sessionId = "session-123";
        String tenantId = "tenant-alice";

        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(tenantId);

        ConversationTurnEntity turn1 = new ConversationTurnEntity();
        turn1.setTenantId(tenantId);
        turn1.setSessionId(sessionId);
        turn1.setRole("user");
        turn1.setContent("Hello");

        ConversationTurnEntity turn2 = new ConversationTurnEntity();
        turn2.setTenantId(tenantId);
        turn2.setSessionId(sessionId);
        turn2.setRole("assistant");
        turn2.setContent("Hi");

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));
        when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId)))
                .thenReturn(Flux.just(turn1, turn2));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(anyString(), anyString()))
                .thenReturn(Mono.empty());
        when(memoryAssembler.assemble(anyString(), anyList(), any(), any()))
                .thenReturn(mock(MemorySnapshot.class));
        when(truncationStrategy.truncate(any(), anyInt()))
                .thenReturn(mock(MemorySnapshot.class));

        // Act
        StepVerifier.create(memoryService.loadSnapshot(sessionId))
                .expectNextCount(1)
                .verifyComplete();

        // Verify turns validation was implicit - no turns had mismatched session ID
        verify(sessionRepository).findBySessionId(sessionId);
        verify(conversationRepository).findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId));
    }

    @Test
    @DisplayName("loadSnapshot should reject mismatched conversation turn session ID")
    void testLoadSnapshot_MismatchedConversationTurnSessionId() {
        // Arrange
        String sessionId = "session-123";
        String tenantId = "tenant-alice";

        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(tenantId);

        ConversationTurnEntity badTurn = new ConversationTurnEntity();
        badTurn.setTenantId(tenantId);
        badTurn.setSessionId("session-999"); // Wrong session ID!
        badTurn.setRole("user");
        badTurn.setContent("Hello");

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));
        when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId)))
                .thenReturn(Flux.just(badTurn));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(anyString(), anyString()))
                .thenReturn(Mono.empty());

        // Act & Assert
        StepVerifier.create(memoryService.loadSnapshot(sessionId))
                .expectError(IllegalStateException.class)
                .verify();
    }

    @Test
    @DisplayName("loadSnapshot should allow valid owned session and turns")
    void testLoadSnapshot_ValidOwnedData() {
        // Arrange
        String sessionId = "session-123";
        String tenantId = "tenant-alice";

        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(tenantId);

        ConversationTurnEntity turn = new ConversationTurnEntity();
        turn.setTenantId(tenantId);
        turn.setSessionId(sessionId);
        turn.setRole("user");
        turn.setContent("Hello");

        MemorySnapshot expectedSnapshot = mock(MemorySnapshot.class);

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));
        when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId)))
                .thenReturn(Flux.just(turn));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(anyString(), anyString()))
                .thenReturn(Mono.empty());
        when(memoryAssembler.assemble(anyString(), anyList(), any(), any()))
                .thenReturn(expectedSnapshot);
        when(truncationStrategy.truncate(expectedSnapshot, 20))
                .thenReturn(expectedSnapshot);

        // Act
        StepVerifier.create(memoryService.loadSnapshot(sessionId))
                .expectNext(expectedSnapshot)
                .verifyComplete();

        // Verify calls were made
        verify(sessionRepository).findBySessionId(sessionId);
        verify(conversationRepository).findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId));
    }

    // ========== saveTurn Read Validation Tests ==========

    @Test
    @DisplayName("saveTurn should validate session ownership before updating")
    void testSaveTurn_ValidateSessionOwnershipOnExistingSession() {
        // Arrange
        String sessionId = "session-123";
        String currentTenantId = "tenant-alice";
        String sessionTenantId = "tenant-bob";

        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(sessionTenantId);

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(currentTenantId, sessionId))
                .thenReturn(Mono.empty());
        when(conversationRepository.save(any(ConversationTurnEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        doThrow(new TenantAccessDeniedException(sessionId, currentTenantId, sessionTenantId))
                .when(accessValidator).validateTenantAccessForSession(sessionId, sessionTenantId);

        // Act & Assert
        StepVerifier.create(memoryService.saveTurn(sessionId, "message", "response"))
                .expectError(TenantAccessDeniedException.class)
                .verify();

        verify(sessionRepository, never()).save(any());
        verify(conversationRepository, never()).save(any());
        verify(memoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("saveTurn should force tenantId from context when creating session")
    void testSaveTurn_CreateSessionForcesTenantFromContext() {
        String sessionId = "session-create-123";
        String tenantId = "tenant-alice";

        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        when(sessionRepository.findBySessionId(sessionId)).thenReturn(Mono.empty());
        when(sessionRepository.save(any(SessionEntity.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(conversationRepository.save(any(ConversationTurnEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantId, sessionId))
                .thenReturn(Mono.empty());
        when(memoryRepository.save(any(MemorySnapshotEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(memoryService.saveTurn(sessionId, "message", "response"))
                .verifyComplete();

        verify(sessionRepository).save(argThat(savedSession ->
                tenantId.equals(savedSession.getTenantId()) && sessionId.equals(savedSession.getSessionId())));
    }

    @Test
    @DisplayName("saveTurn should not modify existing session tenantId")
    void testSaveTurn_DoesNotModifyExistingTenantId() {
        String sessionId = "session-existing-123";
        String tenantId = "tenant-alice";

        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        SessionEntity existingSession = new SessionEntity();
        existingSession.setSessionId(sessionId);
        existingSession.setTenantId(tenantId);
        SessionEntity spySession = spy(existingSession);

        when(sessionRepository.findBySessionId(sessionId)).thenReturn(Mono.just(spySession));
        when(sessionRepository.save(any(SessionEntity.class))).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(conversationRepository.save(any(ConversationTurnEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantId, sessionId))
                .thenReturn(Mono.empty());
        when(memoryRepository.save(any(MemorySnapshotEntity.class)))
                .thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));

        StepVerifier.create(memoryService.saveTurn(sessionId, "message", "response"))
                .verifyComplete();

        verify(spySession, never()).setTenantId(anyString());
        assertEquals(tenantId, spySession.getTenantId());
    }

    // ========== updateContext Read Validation Tests ==========

    @Test
    @DisplayName("updateContext should validate session ownership before updating context")
    void testUpdateContext_ValidateSessionOwnership() {
        // Arrange
        String sessionId = "session-123";
        String currentTenantId = "tenant-alice";
        String sessionTenantId = "tenant-bob";

        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(sessionTenantId);

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));

        doThrow(new TenantAccessDeniedException(sessionId, currentTenantId, sessionTenantId))
                .when(accessValidator).validateTenantAccessForSession(sessionId, sessionTenantId);

        // Act & Assert
        StepVerifier.create(memoryService.updateContext(sessionId, Map.of("key", "value")))
                .expectError(TenantAccessDeniedException.class)
                .verify();

        verify(memoryRepository, never()).save(any());
    }

    // ========== clearContext Read Validation Tests ==========

    @Test
    @DisplayName("clearContext should validate session ownership before clearing")
    void testClearContext_ValidateSessionOwnership() {
        // Arrange
        String sessionId = "session-123";
        String currentTenantId = "tenant-alice";
        String sessionTenantId = "tenant-bob";

        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(sessionTenantId);

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));

        doThrow(new TenantAccessDeniedException(sessionId, currentTenantId, sessionTenantId))
                .when(accessValidator).validateTenantAccessForSession(sessionId, sessionTenantId);

        // Act & Assert
        StepVerifier.create(memoryService.clearContext(sessionId))
                .expectError(TenantAccessDeniedException.class)
                .verify();

        verify(memoryRepository, never()).save(any());
    }

    // ========== purgeSession Read Validation Tests ==========

    @Test
    @DisplayName("purgeSession should validate session ownership before deletion")
    void testPurgeSession_ValidateSessionOwnership() {
        // Arrange
        String sessionId = "session-123";
        String currentTenantId = "tenant-alice";
        String sessionTenantId = "tenant-bob";

        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(sessionTenantId);

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));

        doThrow(new TenantAccessDeniedException(sessionId, currentTenantId, sessionTenantId))
                .when(accessValidator).validateTenantAccessForSession(sessionId, sessionTenantId);

        // Act & Assert
        StepVerifier.create(memoryService.purgeSession(sessionId))
                .expectError(TenantAccessDeniedException.class)
                .verify();

        verify(sessionRepository, never()).deleteBySessionId(sessionId);
        verify(memoryRepository, never()).deleteByTenantIdAndSessionId(anyString(), eq(sessionId));
        verify(conversationRepository, never()).deleteByTenantIdAndSessionId(anyString(), eq(sessionId));
    }

    // ========== Null Check Tests ==========

    @Test
    @DisplayName("loadSnapshot should reject conversation turn with null session ID")
    void testLoadSnapshot_RejectConversationTurnWithNullSessionId() {
        // Arrange
        String sessionId = "session-123";
        String tenantId = "tenant-alice";

        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        SessionEntity session = new SessionEntity();
        session.setSessionId(sessionId);
        session.setTenantId(tenantId);

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(session));
        ConversationTurnEntity invalidTurn = new ConversationTurnEntity();
        invalidTurn.setTenantId(tenantId);
        invalidTurn.setSessionId(null);
        invalidTurn.setRole("user");
        invalidTurn.setContent("Hello");

        when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId)))
                .thenReturn(Flux.just(invalidTurn));
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(anyString(), anyString()))
                .thenReturn(Mono.empty());

        // Act & Assert
        StepVerifier.create(memoryService.loadSnapshot(sessionId))
                .expectError(IllegalStateException.class)
                .verify();
    }

    @Test
    @DisplayName("Defensive null checks prevent invalid session data")
    void testDefensiveNullChecks_InvalidSessionData() {
        // Arrange
        String sessionId = "session-123";
        String tenantId = "tenant-alice";

        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        SessionEntity invalidSession = new SessionEntity();
        invalidSession.setSessionId(sessionId);
        invalidSession.setTenantId(null); // Invalid!

        when(sessionRepository.findBySessionId(sessionId))
                .thenReturn(Mono.just(invalidSession));
        when(conversationRepository.findByTenantIdAndSessionIdOrderByCreatedAtAsc(anyString(), eq(sessionId)))
                .thenReturn(Flux.empty());
        when(memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(anyString(), anyString()))
                .thenReturn(Mono.empty());

        // Act & Assert
        StepVerifier.create(memoryService.loadSnapshot(sessionId))
                .expectError(IllegalStateException.class)
                .verify();
    }
}
