package com.vnova.core.memory.guard;

import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.TenantAccessDeniedException;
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
 * - Publishes security events on violations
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
        }

        @AfterEach
        void tearDown() {
        }

        // ========== Positive Scenarios: Success Cases ==========

        @Test
        @DisplayName("Should allow access when tenant IDs match")
        void testValidateTenantAccess_MatchingTenantIds() {
                // Arrange
                String tenantId = "tenant-123";

                // Act & Assert - should not throw exception
                assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId, tenantId));
        }

        @Test
        @DisplayName("Should allow session access when tenant IDs match")
        void testValidateTenantAccessForSession_MatchingTenantIds() {
                // Arrange
                String tenantId = "tenant-123";
                String sessionId = "session-456";

                // Act & Assert - should not throw exception
                assertDoesNotThrow(() -> validator.validateTenantAccessForSession(sessionId, tenantId, tenantId));
        }

        @Test
        @DisplayName("Should allow access with various tenant ID formats")
        void testValidateTenantAccess_VariousTenantFormats() {
                String[] tenantIds = { "tenant-123", "TENANT-ABC", "t_123_xyz", "999" };

                for (String tenantId : tenantIds) {
                        // Act & Assert
                        assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId, tenantId),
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

                // Act & Assert
                TenantAccessDeniedException exception = assertThrows(
                                TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess(entityTenantId, currentTenantId));

                assertEquals(currentTenantId, exception.getRequestTenantId());
                assertEquals(entityTenantId, exception.getSessionTenantId());
        }

        @Test
        @DisplayName("Should deny session access when tenant IDs don't match")
        void testValidateTenantAccessForSession_MismatchedTenantIds() {
                // Arrange
                String currentTenantId = "tenant-alice";
                String entityTenantId = "tenant-bob";
                String sessionId = "session-xyz";

                // Act & Assert
                TenantAccessDeniedException exception = assertThrows(
                                TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccessForSession(sessionId, entityTenantId,
                                                currentTenantId));

                assertEquals(currentTenantId, exception.getRequestTenantId());
                assertEquals(entityTenantId, exception.getSessionTenantId());
                assertEquals(sessionId, exception.getSessionId());
        }

        @Test
        @DisplayName("Should emit security event when session tenant validation fails")
        void testValidateTenantAccessForSession_EmitsSecurityEvent() {
                String currentTenantId = "tenant-alice";
                String entityTenantId = "tenant-bob";
                String sessionId = "session-xyz";

                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccessForSession(sessionId, entityTenantId,
                                                currentTenantId));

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

                // Act & Assert
                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess(null, currentTenantId));
        }

        @Test
        @DisplayName("Should deny access when entity tenant ID is empty string")
        void testValidateTenantAccess_EmptyEntityTenantId() {
                // Arrange
                String currentTenantId = "tenant-123";

                // Act & Assert
                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess("", currentTenantId));
        }

        @Test
        @DisplayName("Should deny access with case-sensitive comparison")
        void testValidateTenantAccess_CaseSensitiveComparison() {
                // Arrange
                String currentTenantId = "tenant-ABC";
                String lowerCaseId = "tenant-abc";

                // Act & Assert
                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess(lowerCaseId, currentTenantId),
                                "Tenant ID comparison should be case-sensitive");
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when authenticated tenant is not provided")
        void testValidateTenantAccess_MissingAuthenticatedTenant() {
                // Act & Assert
                assertThrows(IllegalArgumentException.class,
                                () -> validator.validateTenantAccess("tenant-123", null));
                assertThrows(IllegalArgumentException.class,
                                () -> validator.validateTenantAccessForSession("session-456", "tenant-123", ""));
        }

        // ========== Edge Cases ==========

        @Test
        @DisplayName("Should handle whitespace in tenant IDs correctly")
        void testValidateTenantAccess_WhespaceInTenantId() {
                // Arrange
                String tenantId = "  tenant-123  ";

                // Act & Assert - exact match including whitespace should succeed
                assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId, tenantId));

                // Different whitespace should fail
                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess("tenant-123", tenantId));
        }

        @Test
        @DisplayName("Should reject access with multiple consecutive failed attempts")
        void testValidateTenantAccess_MultipleFailedAttempts() {
                // Arrange
                String currentTenantId = "tenant-123";
                String wrongTenantId1 = "tenant-999";
                String wrongTenantId2 = "tenant-888";

                // Act & Assert - all attempts should be rejected
                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess(wrongTenantId1, currentTenantId));
                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess(wrongTenantId2, currentTenantId));

                // Correct tenant should still be allowed
                assertDoesNotThrow(() -> validator.validateTenantAccess(currentTenantId, currentTenantId));
        }

        @Test
        @DisplayName("Should be stateless across multiple invocations")
        void testValidateTenantAccess_Stateless() {
                // Arrange
                String tenantId1 = "tenant-1";
                String tenantId2 = "tenant-2";

                // Act & Assert - First validation
                assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId1, tenantId1));

                // Switch context and validate again
                assertDoesNotThrow(() -> validator.validateTenantAccess(tenantId2, tenantId2));

                // Contrast
                assertThrows(TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccess(tenantId1, tenantId2));
        }

        @Test
        @DisplayName("Should provide correct tenant IDs in exception details")
        void testValidateTenantAccess_ExceptionContainsCorrectDetails() {
                // Arrange
                String currentTenantId = "current-tenant";
                String entityTenantId = "entity-tenant";
                String sessionId = "session-123";

                // Act
                TenantAccessDeniedException exception = assertThrows(
                                TenantAccessDeniedException.class,
                                () -> validator.validateTenantAccessForSession(sessionId, entityTenantId,
                                                currentTenantId));

                // Assert
                assertEquals(currentTenantId, exception.getRequestTenantId(),
                                "Exception should contain current tenant ID");
                assertEquals(entityTenantId, exception.getSessionTenantId(),
                                "Exception should contain entity tenant ID");
                assertEquals(sessionId, exception.getSessionId(),
                                "Exception should contain session ID");
        }
}
