package com.vnova.core.memory.guard;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.MissingTenantContextException;
import com.vnova.core.exception.TenantAccessViolationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;

/**
 * Unit tests for {@link MemoryAccessValidator}.
 *
 * Tests verify that the validator correctly:
 * - Allows access when tenant IDs match
 * - Denies access when tenant IDs don't match
 * - Throws appropriate exceptions for missing context
 * - Validates both generic and session-specific access checks
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("MemoryAccessValidator Tests")
class MemoryAccessValidatorTest {

    @Mock
    private EventPublisher eventPublisher;

    private MemoryAccessValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MemoryAccessValidator(eventPublisher);
        TenantContextHolder.clear();
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    // ========== Positive Scenarios: Success Cases ==========

    @Test
    @DisplayName("Should allow access when tenant IDs match")
    void testValidateTenantAccess_MatchingTenantIds() {
        // Arrange
        String tenantId = "tenant-123";
        TenantContextHolder.set(new TenantContext(tenantId, "session-456"));

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId));
    }

    @Test
    @DisplayName("Should allow session access when tenant IDs match")
    void testValidateTenantAccessForSession_MatchingTenantIds() {
        // Arrange
        String tenantId = "tenant-123";
        String sessionId = "session-456";
        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

        // Act & Assert - should not throw exception
        assertDoesNotThrow(() -> validator.validateTenantAccessForSession(sessionId, tenantId));
    }

    @Test
    @DisplayName("Should allow access with various tenant ID formats")
    void testValidateTenantAccess_VariousTenantFormats() {
        String[] tenantIds = { "tenant-123", "TENANT-ABC", "t_123_xyz", "999" };

        for (String tenantId : tenantIds) {
            // Arrange
            TenantContextHolder.clear();
            TenantContextHolder.set(new TenantContext(tenantId, "session-test"));

            // Act & Assert
            assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId),
                    "Should allow access for tenant: " + tenantId);
        }
    }

    // ========== Negative Scenarios: Access Denial ==========

    @Test
    @DisplayName("Should deny access when tenant IDs don't match")
    void testValidateTenantAccess_MismatchedTenantIds() {
        // Arrange
        String currentTenantId = "tenant-123";
        String entityTenantId = "tenant-999";
        TenantContextHolder.set(new TenantContext(currentTenantId, "session-456"));

        // Act & Assert
        TenantAccessViolationException exception = assertThrows(
                TenantAccessViolationException.class,
                () -> validator.validateTenantAccess(entityTenantId));

        assertEquals(currentTenantId, exception.getRequestTenantId());
        assertEquals(entityTenantId, exception.getResourceTenantId());
    }

    @Test
    @DisplayName("Should deny session access when tenant IDs don't match")
    void testValidateTenantAccessForSession_MismatchedTenantIds() {
        // Arrange
        String currentTenantId = "tenant-alice";
        String entityTenantId = "tenant-bob";
        String sessionId = "session-xyz";
        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        // Act & Assert
        TenantAccessViolationException exception = assertThrows(
                TenantAccessViolationException.class,
                () -> validator.validateTenantAccessForSession(sessionId, entityTenantId));

        assertEquals(currentTenantId, exception.getRequestTenantId());
        assertEquals(entityTenantId, exception.getResourceTenantId());
        assertEquals(sessionId, exception.getSessionId());
    }

    @Test
    @DisplayName("Should emit security event when session tenant validation fails")
    void testValidateTenantAccessForSession_EmitsSecurityEvent() {
        String currentTenantId = "tenant-alice";
        String entityTenantId = "tenant-bob";
        String sessionId = "session-xyz";
        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        assertThrows(TenantAccessDeniedException.class,
                () -> validator.validateTenantAccessForSession(sessionId, entityTenantId));

        verify(eventPublisher).publish(argThat(event -> {
            if (event instanceof TenantAccessViolationEvent tv) {
                return sessionId.equals(tv.getEntityId())
                        && currentTenantId.equals(tv.getRequestedTenantId())
                        && entityTenantId.equals(tv.getActualTenantId())
                        && currentTenantId.equals(tv.getTenantId());
            }
            return false;
        }));
    }

    @Test
    @DisplayName("Should deny access when entity tenant ID is null")
    void testValidateTenantAccess_NullEntityTenantId() {
        // Arrange
        String currentTenantId = "tenant-123";
        TenantContextHolder.set(new TenantContext(currentTenantId, "session-456"));

        // Act & Assert
        assertThrows(TenantAccessViolationException.class,
                () -> validator.validateTenantAccess(null));
    }

    @Test
    @DisplayName("Should deny access when entity tenant ID is empty string")
    void testValidateTenantAccess_EmptyEntityTenantId() {
        // Arrange
        String currentTenantId = "tenant-123";
        TenantContextHolder.set(new TenantContext(currentTenantId, "session-456"));

        // Act & Assert
        assertThrows(TenantAccessViolationException.class,
                () -> validator.validateTenantAccess(""));
    }

    @Test
    @DisplayName("Should deny access with case-sensitive comparison")
    void testValidateTenantAccess_CaseSensitiveComparison() {
        // Arrange
        String currentTenantId = "tenant-ABC";
        String lowerCaseId = "tenant-abc";
        TenantContextHolder.set(new TenantContext(currentTenantId, "session-456"));

        // Act & Assert
        assertThrows(TenantAccessViolationException.class,
                () -> validator.validateTenantAccess(lowerCaseId),
                "Tenant ID comparison should be case-sensitive");
    }

    // ========== Negative Scenarios: Missing Context ==========

    @Test
    @DisplayName("Should throw MissingTenantContextException when context is not set")
    void testValidateTenantAccess_MissingContext() {
        // Arrange
        TenantContextHolder.clear();

        // Act & Assert
        assertThrows(MissingTenantContextException.class,
                () -> validator.validateTenantAccess("tenant-123"));
    }

    @Test
    @DisplayName("Should throw MissingTenantContextException for session access when context is not set")
    void testValidateTenantAccessForSession_MissingContext() {
        // Arrange
        TenantContextHolder.clear();

        // Act & Assert
        assertThrows(MissingTenantContextException.class,
                () -> validator.validateTenantAccessForSession("session-456", "tenant-123"));
    }

    // ========== Edge Cases ==========

    @Test
    @DisplayName("Should handle whitespace in tenant IDs correctly")
    void testValidateTenantAccess_WhespaceInTenantId() {
        // Arrange
        String tenantId = "  tenant-123  ";
        TenantContextHolder.set(new TenantContext(tenantId, "session-456"));

        // Act & Assert - exact match including whitespace should succeed
        assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId));

        // Different whitespace should fail
        assertThrows(TenantAccessViolationException.class,
                () -> validator.validateTenantAccess("tenant-123"));
    }

    @Test
    @DisplayName("Should reject access with multiple consecutive failed attempts")
    void testValidateTenantAccess_MultipleFailedAttempts() {
        // Arrange
        String currentTenantId = "tenant-123";
        String wrongTenantId1 = "tenant-999";
        String wrongTenantId2 = "tenant-888";
        TenantContextHolder.set(new TenantContext(currentTenantId, "session-456"));

        // Act & Assert - all attempts should be rejected
        assertThrows(TenantAccessViolationException.class,
                () -> validator.validateTenantAccess(wrongTenantId1));
        assertThrows(TenantAccessViolationException.class,
                () -> validator.validateTenantAccess(wrongTenantId2));

        // Correct tenant should still be allowed
        assertDoesNotThrow(() -> validator.validateTenantAccess(currentTenantId));
    }

    @Test
    @DisplayName("Should be stateless across multiple invocations")
    void testValidateTenantAccess_Stateless() {
        // Arrange
        String tenantId1 = "tenant-1";
        String tenantId2 = "tenant-2";

        // Act & Assert - First validation
        TenantContextHolder.set(new TenantContext(tenantId1, "session-1"));
        assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId1));

        // Switch context and validate again
        TenantContextHolder.clear();
        TenantContextHolder.set(new TenantContext(tenantId2, "session-2"));
        assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId2));

        // Back to first tenant
        TenantContextHolder.clear();
        TenantContextHolder.set(new TenantContext(tenantId1, "session-1"));
        assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId1));

        // Validator should work correctly without any state issues
    }

    @Test
    @DisplayName("Should provide correct tenant IDs in exception details")
    void testValidateTenantAccess_ExceptionContainsCorrectDetails() {
        // Arrange
        String currentTenantId = "current-tenant";
        String entityTenantId = "entity-tenant";
        String sessionId = "session-123";
        TenantContextHolder.set(new TenantContext(currentTenantId, sessionId));

        // Act
        TenantAccessViolationException exception = assertThrows(
                TenantAccessViolationException.class,
                () -> validator.validateTenantAccessForSession(sessionId, entityTenantId));

        // Assert
        assertEquals(currentTenantId, exception.getRequestTenantId(),
                "Exception should contain current tenant ID");
        assertEquals(entityTenantId, exception.getResourceTenantId(),
                "Exception should contain entity tenant ID");
        assertEquals(sessionId, exception.getSessionId(),
                "Exception should contain session ID");
    }
}
