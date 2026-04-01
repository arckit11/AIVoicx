package com.vnova.core.memory.guard;

/**
 * Integration examples demonstrating how to use MemoryAccessValidator
 * in the memory service layer.
 *
 * This document shows best practices for integrating the gateway into
 * memory operations to ensure consistent tenant validation.
 */
public class MemoryAccessValidatorIntegrationExamples {

    /**
     * EXAMPLE 1: Using MemoryAccessValidator in MemoryServiceImpl
     *
     * <pre>
     * {@code
     * @Service
     * public class MemoryServiceImpl implements MemoryService {
     *
     *     private final MemoryAccessValidator accessValidator;
     *     private final SessionRepository sessionRepository;
     *     // ... other dependencies
     *
     *     public MemoryServiceImpl(MemoryAccessValidator accessValidator,
     *                              SessionRepository sessionRepository,
     *                              // ... other dependencies
     *                              ) {
     *         this.accessValidator = accessValidator;
     *         this.sessionRepository = sessionRepository;
     *     }
     *
     *     @Override
     *     public Mono<MemorySnapshot> loadSnapshot(String sessionId) {
     *         String tenantId = getRequiredTenantId();
     *
     *         return sessionRepository.findBySessionId(sessionId)
     *             .flatMap(session -> {
     *                 // GUARD: Validate tenant access before proceeding
     *                 accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId());
     *
     *                 return Mono.just(session);
     *             })
     *             // ... load and assemble memory snapshot
     *             .switchIfEmpty(Mono.defer(() -> {
     *                 // Handle missing session
     *             }));
     *     }
     *
     *     @Override
     *     public Mono<Void> updateContext(String sessionId, Map<String, Object> contextUpdates) {
     *         String tenantId = getRequiredTenantId();
     *
     *         return sessionRepository.findBySessionId(sessionId)
     *             .flatMap(session -> {
     *                 // GUARD: Validate tenant access before updating context
     *                 accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId());
     *
     *                 // Load persisted context
     *                 return loadPersistedContext(tenantId, sessionId);
     *             })
     *             // ... merge updates and persist
     *             ;
     *     }
     * }
     * }
     * </pre>
     */
    public static final String SERVICE_INTEGRATION_EXAMPLE =
        "See code examples above for MemoryServiceImpl integration";

    /**
     * EXAMPLE 2: Using MemoryAccessValidator in Repository Operations
     *
     * <pre>
     * {@code
     * @Component
     * public class MemoryRepositoryGuard {
     *
     *     private final MemoryAccessValidator accessValidator;
     *     private final MemoryRepository memoryRepository;
     *
     *     // ...
     *
     *     public Mono<MemorySnapshotEntity> findMemorySnapshot(String tenantId, String sessionId) {
     *         // GUARD: Validate access before querying
     *         accessValidator.validateTenantAccessForSession(sessionId, tenantId);
     *
     *         return memoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(tenantId, sessionId);
     *     }
     *
     *     public Mono<Void> deleteMemory(String tenantId, String sessionId) {
     *         // GUARD: Validate access before deletion
     *         accessValidator.validateTenantAccessForSession(sessionId, tenantId);
     *
     *         return memoryRepository.deleteByTenantIdAndSessionId(tenantId, sessionId);
     *     }
     * }
     * }
     * </pre>
     */
    public static final String REPOSITORY_INTEGRATION_EXAMPLE =
        "See code examples above for repository-level integration";

    /**
     * BEST PRACTICES
     *
     * 1. INJECT THE VALIDATOR
     *    - Always inject MemoryAccessValidator as a dependency
     *    - It's a stateless Spring Component, safe to inject
     *
     * 2. GUARD ENTRY POINTS
     *    - Validate access at the service layer entry points
     *    - Validate immediately after loading an entity
     *    - Validate before any READ or WRITE operation
     *
     * 3. VALIDATION POINTS
     *    ✓ loadSnapshot(sessionId) - after loading session
     *    ✓ saveTurn(sessionId, ...) - before persisting
     *    ✓ updateContext(sessionId, ...) - after loading context entity
     *    ✓ clearContext(sessionId) - after loading entity
     *    ✓ purgeSession(sessionId) - before deletion
     *
     * 4. EXCEPTION HANDLING
     *    - TenantAccessDeniedException is automatically mapped to HTTP 403 (Forbidden)
     *    - MissingTenantContextException is mapped to HTTP 401 (Unauthorized)
     *    - No additional error handling needed at service level
     *
     * 5. TRANSACTION BOUNDARIES
     *    - Validation should occur within transaction boundaries
     *    - Use @Transactional annotation on methods that validate
     *
     * 6. PERFORMANCE
     *    - Validation is O(1) - simple string comparison
     *    - No database lookups needed
     *    - Negligible performance impact
     *
     * 7. TESTING
     *    - Unit test the guard with mock TenantContextHolder
     *    - Integration test the guard with actual context setup
     *    - Test both success and failure scenarios
     */

    /**
     * MIGRATION STEPS FOR EXISTING CODE
     *
     * If you have existing memory service code, follow these steps:
     *
     * 1. Inject MemoryAccessValidator
     *    - Add field: private final MemoryAccessValidator accessValidator;
     *    - Add to constructor
     *
     * 2. Identify all entity loads
     *    - Find all sessionRepository.findBySessionId() calls
     *    - Find all memoryRepository queries
     *
     * 3. Add validation calls
     *    - After loading session: accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId());
     *    - After loading memory: accessValidator.validateTenantAccess(entity.getTenantId());
     *
     * 4. Run tests
     *    - Unit tests to verify guards work
     *    - Integration tests to verify no functionality broken
     *
     * 5. Code review
     *    - Ensure all data access points are guarded
     *    - Ensure no sensitive operations are unprotected
     */

    /**
     * COMMON PATTERNS
     */
    public static class CommonPatterns {

        /**
         * Pattern 1: Session-based access validation
         * Use when validating access to a specific session and its data.
         */
        public static final String SESSION_PATTERN = """
            accessValidator.validateTenantAccessForSession(sessionId, entity.getTenantId());
            """;

        /**
         * Pattern 2: Entity tenant validation
         * Use for generic entity validation when session ID is not relevant.
         */
        public static final String ENTITY_PATTERN = """
            accessValidator.validateTenantAccess(entity.getTenantId());
            """;

        /**
         * Pattern 3: Chained validation in Mono operations
         * Use in reactive chains to validate before operations.
         */
        public static final String REACTIVE_PATTERN = """
            return sessionRepository.findBySessionId(sessionId)
                .doOnNext(session -> accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId()))
                .flatMap(session -> /* continue operation */);
            """;
    }
}
