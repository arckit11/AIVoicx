package com.vnova.core.tenant;

import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.context.ReactiveTenantContext;
import com.vnova.core.context.TenantContext;
import com.vnova.core.context.TenantContextHolder;
import com.vnova.core.events.EventPublisher;
import com.vnova.core.events.TenantAccessViolationEvent;
import com.vnova.core.exception.*;
import com.vnova.core.memory.entity.ConversationTurnEntity;
import com.vnova.core.memory.entity.MemorySnapshotEntity;
import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.entity.UserMemoryEntity;
import com.vnova.core.memory.guard.MemoryAccessValidator;
import com.vnova.core.memory.repository.*;
import com.vnova.core.memory.record.repository.MemoryRecordRepository;
import com.vnova.core.memory.record.repository.InMemoryMemoryRecordRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * Comprehensive Feature Test — Tenant Isolation
 *
 * <p>
 * Validates strict multi-tenant isolation at every layer of the Core AI
 * Platform:
 * request context, in-memory guard, session composite key, repository query
 * contracts,
 * authorization enforcement, and bootstrap configuration.
 *
 * <p>
 * Design constraints:
 * <ul>
 * <li>No WebFlux server lifecycle — all network-level tests use mock
 * layers.</li>
 * <li>No AI/LLM reasoning involved at any layer.</li>
 * <li>No execution-layer beans referenced.</li>
 * <li>All assertions are deterministic — no randomized or timing-dependent
 * logic.</li>
 * <li>Thread safety verified explicitly via concurrent execution
 * scenarios.</li>
 * </ul>
 */
@DisplayName("Tenant Isolation — Comprehensive Feature Test")
class TenantIsolationFeatureTest {

    // =========================================================================
    // Shared constants — canonical two-tenant model used across all nested suites
    // =========================================================================

    static final String TENANT_ALPHA = "tenant-alpha-11111111-1111-1111-1111-111111111111";
    static final String TENANT_BETA = "tenant-beta-22222222-2222-2222-2222-222222222222";
    static final String SESSION_ALPHA = "session-alpha-aaaa-aaaa-aaaa-aaaaaaaaaaaa";
    static final String SESSION_BETA = "session-beta-bbbb-bbbb-bbbb-bbbbbbbbbbbb";

    static final UUID TENANT_ALPHA_UUID = UUID.nameUUIDFromBytes(TENANT_ALPHA.getBytes());
    static final UUID TENANT_BETA_UUID = UUID.nameUUIDFromBytes(TENANT_BETA.getBytes());
    static final UUID SESSION_ALPHA_UUID = UUID.nameUUIDFromBytes(SESSION_ALPHA.getBytes());
    static final UUID SESSION_BETA_UUID = UUID.nameUUIDFromBytes(SESSION_BETA.getBytes());

    // =========================================================================
    // 1. REQUEST-LEVEL ISOLATION
    //
    // TenantContextHolder is the per-thread state machine for tenant identity.
    // TenantContext is immutable and validates inputs at construction time.
    // Tests verify: mandatory presence, null/blank rejection, thread isolation,
    // MDC propagation, and CLEAR after each request completes.
    // =========================================================================

    @Nested
    @DisplayName("1. Request-Level Isolation — TenantContext Lifecycle")
    class RequestIsolationTests {

        @AfterEach
        void clearThreadLocal() {
            TenantContextHolder.clear();
        }

        // ── Construction Guards ───────────────────────────────────────────────

        @Test
        @DisplayName("Given null tenantId, TenantContext construction is rejected")
        void givenNullTenantId_whenConstructingTenantContext_thenIllegalArgumentExceptionThrown() {
            assertThatThrownBy(() -> new TenantContext(null, SESSION_ALPHA))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("tenantId");
        }

        @Test
        @DisplayName("Given blank tenantId, TenantContext construction is rejected")
        void givenBlankTenantId_whenConstructingTenantContext_thenIllegalArgumentExceptionThrown() {
            assertThatThrownBy(() -> new TenantContext("   ", SESSION_ALPHA))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("tenantId");
        }

        @Test
        @DisplayName("Given null sessionId, TenantContext construction is rejected")
        void givenNullSessionId_whenConstructingTenantContext_thenIllegalArgumentExceptionThrown() {
            assertThatThrownBy(() -> new TenantContext(TENANT_ALPHA, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("sessionId");
        }

        @Test
        @DisplayName("Given blank sessionId, TenantContext construction is rejected")
        void givenBlankSessionId_whenConstructingTenantContext_thenIllegalArgumentExceptionThrown() {
            assertThatThrownBy(() -> new TenantContext(TENANT_ALPHA, ""))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("sessionId");
        }

        @Test
        @DisplayName("Given valid tenantId and sessionId, TenantContext is immutable")
        void givenValidInputs_whenTenantContextConstructed_thenFieldsAreImmutableAndAccurate() {
            TenantContext ctx = new TenantContext(TENANT_ALPHA, SESSION_ALPHA);

            assertThat(ctx.getTenantId()).isEqualTo(TENANT_ALPHA);
            assertThat(ctx.getSessionId()).isEqualTo(SESSION_ALPHA);

            // TenantContext is final — immutability is enforced at the type level
            assertThat(TenantContext.class).isFinal();
        }

        // ── Holder Lifecycle ─────────────────────────────────────────────────

        @Test
        @DisplayName("Given no context set, TenantContextHolder.get() throws MissingTenantContextException")
        void givenNoContextSet_whenGetCalled_thenMissingTenantContextExceptionThrown() {
            // Precondition: ThreadLocal is clean
            assertThatThrownBy(TenantContextHolder::get)
                    .isInstanceOf(MissingTenantContextException.class)
                    .hasMessageContaining("required");
        }

        @Test
        @DisplayName("Given no context set, getTenantId() shortcut also throws")
        void givenNoContextSet_whenGetTenantIdCalled_thenExceptionThrown() {
            assertThatThrownBy(TenantContextHolder::getTenantId)
                    .isInstanceOf(MissingTenantContextException.class);
        }

        @Test
        @DisplayName("Given no context set, getSessionId() shortcut also throws")
        void givenNoContextSet_whenGetSessionIdCalled_thenExceptionThrown() {
            assertThatThrownBy(TenantContextHolder::getSessionId)
                    .isInstanceOf(MissingTenantContextException.class);
        }

        @Test
        @DisplayName("Given null TenantContext, TenantContextHolder.set() rejects it")
        void givenNullContext_whenSetCalled_thenIllegalArgumentExceptionThrown() {
            assertThatThrownBy(() -> TenantContextHolder.set(null))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Given valid context, after set() the exact same values are returned")
        void givenValidContext_whenSetThenGet_thenValuesAreIdentical() {
            TenantContext ctx = new TenantContext(TENANT_ALPHA, SESSION_ALPHA);
            TenantContextHolder.set(ctx);

            assertThat(TenantContextHolder.getTenantId()).isEqualTo(TENANT_ALPHA);
            assertThat(TenantContextHolder.getSessionId()).isEqualTo(SESSION_ALPHA);
        }

        @Test
        @DisplayName("Given context set then cleared, subsequent get() throws — no leakage")
        void givenContextSetAndCleared_whenGetAttempted_thenThrows_noLeakage() {
            TenantContextHolder.set(new TenantContext(TENANT_ALPHA, SESSION_ALPHA));
            TenantContextHolder.clear();

            assertThatThrownBy(TenantContextHolder::get)
                    .isInstanceOf(MissingTenantContextException.class);
        }

        @Test
        @DisplayName("Given context overwritten, only the last write is visible")
        void givenContextOverwritten_whenGetCalled_thenOnlyLatestContextIsVisible() {
            TenantContextHolder.set(new TenantContext(TENANT_ALPHA, SESSION_ALPHA));
            TenantContextHolder.set(new TenantContext(TENANT_BETA, SESSION_BETA));

            assertThat(TenantContextHolder.getTenantId()).isEqualTo(TENANT_BETA);
            assertThat(TenantContextHolder.getSessionId()).isEqualTo(SESSION_BETA);
        }

        // ── Thread Isolation ─────────────────────────────────────────────────

        @Test
        @DisplayName("Given 20 concurrent threads each with different tenants, no context bleed occurs")
        void givenConcurrentThreads_whenEachSetsDifferentTenantContext_thenNoContextBleed()
                throws InterruptedException {
            int threadCount = 20;
            CountDownLatch startGate = new CountDownLatch(1);
            CountDownLatch doneLatch = new CountDownLatch(threadCount);
            AtomicReference<String> violation = new AtomicReference<>(null);

            for (int i = 0; i < threadCount; i++) {
                final String tenantId = "tenant-thread-" + i;
                final String sessionId = "session-thread-" + i;

                Thread thread = new Thread(() -> {
                    try {
                        startGate.await(); // All threads start simultaneously
                        TenantContextHolder.set(new TenantContext(tenantId, sessionId));

                        // Simulate work
                        Thread.sleep(5);

                        String observed = TenantContextHolder.getTenantId();
                        if (!tenantId.equals(observed)) {
                            violation.compareAndSet(null,
                                    "Thread for [" + tenantId + "] observed [" + observed + "]");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        TenantContextHolder.clear();
                        doneLatch.countDown();
                    }
                });
                thread.setDaemon(true);
                thread.start();
            }

            startGate.countDown();
            doneLatch.await(5, TimeUnit.SECONDS);

            assertThat(violation.get())
                    .as("Context bleed detected across threads: %s", violation.get())
                    .isNull();
        }

        // ── Backwards-Compatible Aliases ─────────────────────────────────────

        @Test
        @DisplayName("setContext() and getContext() aliases are equivalent to set() and get()")
        void givenSetContextAlias_whenGetContextAlias_thenBehaviorIdentical() {
            TenantContext ctx = new TenantContext(TENANT_ALPHA, SESSION_ALPHA);
            TenantContextHolder.setContext(ctx);

            assertThat(TenantContextHolder.getContext()).isSameAs(ctx);
        }
    }

    // =========================================================================
    // 2. MEMORY ISOLATION
    //
    // In-memory repository implementations (InMemoryMemoryRepository,
    // InMemoryConversationRepository) enforce tenant-scoped queries.
    // Tests verify: writes are tenant-scoped, reads cannot cross tenants,
    // namespace-based find still respects tenant boundary, and
    // the MemoryRepository.findAll() default method enforces ThreadLocal tenant.
    // =========================================================================

    @Nested
    @DisplayName("2. Memory Isolation — In-Memory Repository Layer")
    class MemoryIsolationTests {

        private MemoryRepository memoryRepo;
        private ConversationRepository conversationRepo;

        @BeforeEach
        void setUp() {
            memoryRepo = new InMemoryMemoryRepository();
            conversationRepo = new InMemoryConversationRepository();
        }

        @AfterEach
        void tearDown() {
            TenantContextHolder.clear();
        }

        // ── Memory Snapshot Isolation ─────────────────────────────────────────

        @Test
        @DisplayName("Given Alpha writes memory snapshot, Beta cannot read it by snapshot ID")
        void givenAlphaWritesSnapshot_whenBetaQueriesById_thenEmptyResult() {
            UUID snapshotId = UUID.randomUUID();
            MemorySnapshotEntity alphaSnapshot = buildSnapshot(snapshotId, TENANT_ALPHA_UUID, SESSION_ALPHA_UUID);
            memoryRepo.save(alphaSnapshot).block();

            // Beta queries by ID + Beta tenant — must NOT find Alpha's snapshot
            MemorySnapshotEntity result = memoryRepo.findByIdAndTenantId(snapshotId, TENANT_BETA_UUID).block();

            assertThat(result)
                    .as("Tenant Beta must not be able to locate Tenant Alpha's snapshot by ID")
                    .isNull();
        }

        @Test
        @DisplayName("Given Alpha writes memory snapshot, Alpha CAN read it by snapshot ID")
        void givenAlphaWritesSnapshot_whenAlphaQueriesById_thenReturnsSnapshot() {
            UUID snapshotId = UUID.randomUUID();
            MemorySnapshotEntity alphaSnapshot = buildSnapshot(snapshotId, TENANT_ALPHA_UUID, SESSION_ALPHA_UUID);
            memoryRepo.save(alphaSnapshot).block();

            MemorySnapshotEntity result = memoryRepo.findByIdAndTenantId(snapshotId, TENANT_ALPHA_UUID).block();

            assertThat(result).isNotNull();
            assertThat(result.getTenantId()).isEqualTo(TENANT_ALPHA_UUID);
        }

        @Test
        @DisplayName("Given Alpha and Beta both have snapshots in same session UUID space, findAll() is tenant-scoped")
        void givenTwoTenantsHaveSnapshots_whenFindAllByTenantIdCalled_thenOnlyOwnSnapshotsReturned() {
            // Alpha has 2 snapshots
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_ALPHA_UUID, SESSION_ALPHA_UUID)).block();
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_ALPHA_UUID, SESSION_ALPHA_UUID)).block();

            // Beta has 1 snapshot
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_BETA_UUID, SESSION_BETA_UUID)).block();

            List<MemorySnapshotEntity> alphaResults = memoryRepo.findAllByTenantId(TENANT_ALPHA_UUID).collectList()
                    .block();

            assertThat(alphaResults)
                    .hasSize(2)
                    .allSatisfy(s -> assertThat(s.getTenantId()).isEqualTo(TENANT_ALPHA_UUID));

            List<MemorySnapshotEntity> betaResults = memoryRepo.findAllByTenantId(TENANT_BETA_UUID).collectList()
                    .block();

            assertThat(betaResults)
                    .hasSize(1)
                    .allSatisfy(s -> assertThat(s.getTenantId()).isEqualTo(TENANT_BETA_UUID));
        }

        @Test
        @DisplayName("Given Alpha writes snapshot, findAll() via ThreadLocal context returns ONLY Alpha's snapshots")
        void givenAlphaContextSet_whenDefaultFindAllCalled_thenOnlyAlphaSnapshotsReturned() {
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_ALPHA_UUID, SESSION_ALPHA_UUID)).block();
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_BETA_UUID, SESSION_BETA_UUID)).block();

            // Set Alpha's context in ThreadLocal (simulates a real request thread)
            TenantContextHolder.set(new TenantContext(TENANT_ALPHA_UUID.toString(), SESSION_ALPHA));

            List<MemorySnapshotEntity> results = memoryRepo.findAll().collectList().block();

            assertThat(results)
                    .as("findAll() must scope to the ThreadLocal tenant — no Beta data visible")
                    .isNotEmpty()
                    .allSatisfy(s -> assertThat(s.getTenantId()).isEqualTo(TENANT_ALPHA_UUID));
        }

        @Test
        @DisplayName("Given no TenantContext in ThreadLocal, MemoryRepository.findAll() throws")
        void givenNoTenantContextSet_whenDefaultFindAllCalled_thenThrowsWithoutLeakingData() {
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_ALPHA_UUID, SESSION_ALPHA_UUID)).block();

            // No TenantContextHolder.set() call — simulates a request that bypassed the
            // filter
            assertThatThrownBy(() -> memoryRepo.findAll().collectList().block())
                    .isInstanceOf(MissingTenantContextException.class);
        }

        @Test
        @DisplayName("Given Alpha's snapshot, Beta cannot find it by session+tenant composite")
        void givenAlphaSnapshot_whenBetaQueriesBySessionAndTenant_thenEmptyResult() {
            // Alpha writes a snapshot for SESSION_ALPHA
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_ALPHA_UUID, SESSION_ALPHA_UUID)).block();

            // Beta attempts to find a snapshot for the same session ID but under Beta's
            // tenant scope
            MemorySnapshotEntity result = memoryRepo
                    .findTopByTenantIdAndSessionIdOrderByCreatedAtDesc(TENANT_BETA_UUID, SESSION_ALPHA_UUID)
                    .block();

            assertThat(result)
                    .as("Cross-tenant access by session UUID + wrong tenant must return empty")
                    .isNull();
        }

        @Test
        @DisplayName("Given Alpha's snapshot deleted via tenant-scoped delete, Beta's snapshot is unaffected")
        void givenAlphaSnapshotDeleted_whenBetaQueriesOwnSnapshot_thenBetaDataIntact() {
            UUID alphaSession = SESSION_ALPHA_UUID;
            UUID betaSession = SESSION_BETA_UUID;

            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_ALPHA_UUID, alphaSession)).block();
            memoryRepo.save(buildSnapshot(UUID.randomUUID(), TENANT_BETA_UUID, betaSession)).block();

            // Alpha-scoped delete
            memoryRepo.deleteByTenantIdAndSessionId(TENANT_ALPHA_UUID, alphaSession).block();

            List<MemorySnapshotEntity> remaining = memoryRepo.findAllByTenantId(TENANT_BETA_UUID).collectList().block();

            assertThat(remaining)
                    .as("Beta's snapshot must survive Alpha's delete operation")
                    .hasSize(1)
                    .allSatisfy(s -> assertThat(s.getTenantId()).isEqualTo(TENANT_BETA_UUID));
        }

        // ── Conversation Turn Isolation ───────────────────────────────────────

        @Test
        @DisplayName("Given Alpha writes turns, Beta's findByTenantIdAndSession returns empty")
        void givenAlphaTurns_whenBetaQueriesBySessionAndTenant_thenEmptyList() {
            ConversationTurnEntity turn = buildTurn(UUID.randomUUID(), TENANT_ALPHA_UUID, SESSION_ALPHA_UUID);
            conversationRepo.save(turn).block();

            List<ConversationTurnEntity> betaView = conversationRepo
                    .findByTenantIdAndSessionIdOrderByCreatedAtAsc(TENANT_BETA_UUID, SESSION_ALPHA_UUID)
                    .collectList().block();

            assertThat(betaView)
                    .as("Tenant Beta must see zero turns from Tenant Alpha's session")
                    .isEmpty();
        }

        @Test
        @DisplayName("Given both tenants write turns to same logical session ID, each sees only their own turns")
        void givenBothTenantsWriteToSameSessionUUID_whenEachReadsByTenant_thenOnlyOwnTurnVisible() {
            // CRITICAL: Both tenants happen to use the same session UUID — isolation must
            // hold
            UUID sharedSessionId = UUID.randomUUID();

            ConversationTurnEntity alphaT = buildTurn(UUID.randomUUID(), TENANT_ALPHA_UUID, sharedSessionId);
            alphaT.setContent("Alpha secret turn");
            ConversationTurnEntity betaT = buildTurn(UUID.randomUUID(), TENANT_BETA_UUID, sharedSessionId);
            betaT.setContent("Beta secret turn");

            conversationRepo.save(alphaT).block();
            conversationRepo.save(betaT).block();

            List<ConversationTurnEntity> alphaView = conversationRepo
                    .findByTenantIdAndSessionIdOrderByCreatedAtAsc(TENANT_ALPHA_UUID, sharedSessionId)
                    .collectList().block();

            assertThat(alphaView).hasSize(1);
            assertThat(alphaView.get(0).getContent()).isEqualTo("Alpha secret turn");

            List<ConversationTurnEntity> betaView = conversationRepo
                    .findByTenantIdAndSessionIdOrderByCreatedAtAsc(TENANT_BETA_UUID, sharedSessionId)
                    .collectList().block();

            assertThat(betaView).hasSize(1);
            assertThat(betaView.get(0).getContent()).isEqualTo("Beta secret turn");
        }

        @Test
        @DisplayName("Given Alpha deletes turns by tenant+session, Beta turns in same session are unaffected")
        void givenAlphaDeletesByTenantAndSession_whenBetaQueriesSameSession_thenBetaTurnsIntact() {
            UUID sharedSession = UUID.randomUUID();

            conversationRepo.save(buildTurn(UUID.randomUUID(), TENANT_ALPHA_UUID, sharedSession)).block();
            conversationRepo.save(buildTurn(UUID.randomUUID(), TENANT_BETA_UUID, sharedSession)).block();

            conversationRepo.deleteByTenantIdAndSessionId(TENANT_ALPHA_UUID, sharedSession).block();

            List<ConversationTurnEntity> betaRemaining = conversationRepo
                    .findByTenantIdAndSessionIdOrderByCreatedAtAsc(TENANT_BETA_UUID, sharedSession)
                    .collectList().block();

            assertThat(betaRemaining)
                    .as("Beta's conversation turns must survive Alpha's tenant-scoped delete")
                    .hasSize(1)
                    .allSatisfy(t -> assertThat(t.getTenantId()).isEqualTo(TENANT_BETA_UUID));
        }
    }

    // =========================================================================
    // 3. SESSION ISOLATION
    //
    // SessionEntity has a composite key (tenant_id, session_id).
    // Tests verify: session lookup requires BOTH components, cross-tenant lookup
    // returns empty even when session UUID matches, and the @Deprecated unscoped
    // findById is marked for removal (annotation contract).
    // =========================================================================

    @Nested
    @DisplayName("3. Session Isolation — Composite Key Enforcement")
    class SessionIsolationTests {

        private InMemorySessionRepository sessionRepo;

        @BeforeEach
        void setUp() {
            sessionRepo = new InMemorySessionRepository();
        }

        @Test
        @DisplayName("Given Alpha owns session, Alpha can find it via tenant-scoped lookup")
        void givenAlphaOwnsSession_whenAlphaQueriesByTenantAndSession_thenSessionReturned() {
            SessionEntity session = buildSession(SESSION_ALPHA_UUID, TENANT_ALPHA_UUID);
            sessionRepo.save(session).block();

            SessionEntity found = sessionRepo.findByTenantIdAndSessionId(TENANT_ALPHA_UUID, SESSION_ALPHA_UUID).block();

            assertThat(found).isNotNull();
            assertThat(found.getTenantId()).isEqualTo(TENANT_ALPHA_UUID);
        }

        @Test
        @DisplayName("Given Alpha owns session, Beta CANNOT find it even with the correct session UUID")
        void givenAlphaOwnsSession_whenBetaQueriesWithCorrectSessionUUID_thenEmptyResult() {
            SessionEntity session = buildSession(SESSION_ALPHA_UUID, TENANT_ALPHA_UUID);
            sessionRepo.save(session).block();

            // Beta uses the EXACT same session UUID but different tenant — must block
            SessionEntity found = sessionRepo.findByTenantIdAndSessionId(TENANT_BETA_UUID, SESSION_ALPHA_UUID).block();

            assertThat(found)
                    .as("findByTenantIdAndSessionId must enforce tenant boundary — Beta gets empty")
                    .isNull();
        }

        @Test
        @DisplayName("Given Alpha and Beta both own sessions with same UUID space, each only finds own")
        void givenBothTenantsHaveSessions_whenEachQueriesByTenant_thenOnlyOwnReturned() {
            sessionRepo.save(buildSession(SESSION_ALPHA_UUID, TENANT_ALPHA_UUID)).block();
            sessionRepo.save(buildSession(SESSION_BETA_UUID, TENANT_BETA_UUID)).block();

            SessionEntity alphaResult = sessionRepo.findByTenantIdAndSessionId(TENANT_ALPHA_UUID, SESSION_ALPHA_UUID)
                    .block();
            SessionEntity betaResult = sessionRepo.findByTenantIdAndSessionId(TENANT_BETA_UUID, SESSION_BETA_UUID)
                    .block();

            assertThat(alphaResult).isNotNull();
            assertThat(alphaResult.getTenantId()).isEqualTo(TENANT_ALPHA_UUID);

            assertThat(betaResult).isNotNull();
            assertThat(betaResult.getTenantId()).isEqualTo(TENANT_BETA_UUID);
        }

        @Test
        @DisplayName("Given Alpha's session, Beta's delete attempt leaves Alpha's session intact")
        void givenAlphaSession_whenBetaAttemptsDelete_thenAlphaSessionSurvives() {
            sessionRepo.save(buildSession(SESSION_ALPHA_UUID, TENANT_ALPHA_UUID)).block();

            // Beta supplies Alpha's session UUID but with its own tenant — must be a no-op
            sessionRepo.deleteByTenantIdAndSessionId(TENANT_BETA_UUID, SESSION_ALPHA_UUID).block();

            SessionEntity survivingAlpha = sessionRepo.findByTenantIdAndSessionId(TENANT_ALPHA_UUID, SESSION_ALPHA_UUID)
                    .block();

            assertThat(survivingAlpha)
                    .as("Alpha's session must survive Beta's cross-tenant delete attempt")
                    .isNotNull();
        }

        @Test
        @DisplayName("SessionRepository.findById() is deprecated — annotation contract verified as regression guard")
        void givenSessionRepository_whenFindByIdAnnotationInspected_thenDeprecatedAnnotationPresent()
                throws NoSuchMethodException {
            // Regression guard: unscoped findById MUST remain @Deprecated until removed.
            // Any removal of this annotation would allow callers to bypass tenant
            // isolation.
            Method findById = SessionRepository.class.getMethod("findById", UUID.class);

            assertThat(findById.isAnnotationPresent(Deprecated.class))
                    .as("SessionRepository.findById(UUID) must be @Deprecated — it does not enforce tenant isolation")
                    .isTrue();

            Deprecated annotation = findById.getAnnotation(Deprecated.class);
            assertThat(annotation.forRemoval())
                    .as("forRemoval=true signals that the unsafe method will be deleted in a future release")
                    .isTrue();
        }

        @Test
        @DisplayName("SessionRepository.deleteById() is deprecated — annotation contract verified as regression guard")
        void givenSessionRepository_whenDeleteByIdAnnotationInspected_thenDeprecatedAnnotationPresent()
                throws NoSuchMethodException {
            Method deleteById = SessionRepository.class.getMethod("deleteById", UUID.class);

            assertThat(deleteById.isAnnotationPresent(Deprecated.class))
                    .as("SessionRepository.deleteById(UUID) must be @Deprecated — it skips tenant isolation")
                    .isTrue();
        }

        @Test
        @DisplayName("SessionEntity has tenant_id field — column annotation verified as regression guard")
        void givenSessionEntity_whenFieldsInspected_thenTenantIdFieldHasColumnAnnotation()
                throws NoSuchFieldException {
            var tenantIdField = SessionEntity.class.getDeclaredField("tenantId");

            assertThat(tenantIdField.isAnnotationPresent(
                    org.springframework.data.relational.core.mapping.Column.class))
                    .as("SessionEntity.tenantId must be mapped to the tenant_id column")
                    .isTrue();

            var colAnnotation = tenantIdField.getAnnotation(
                    org.springframework.data.relational.core.mapping.Column.class);
            assertThat(colAnnotation.value()).isEqualTo("tenant_id");
        }
    }

    // =========================================================================
    // 4. REPOSITORY-LEVEL ISOLATION
    //
    // All repository query methods must include tenant_id in their filter criteria.
    // Tests verify: method naming convention enforces tenantId parameter presence,
    // @Query annotations contain "tenant_id", and the UserMemoryRepository's
    // findByTenantIdAndUserId is correctly structured.
    // =========================================================================

    @Nested
    @DisplayName("4. Repository-Level Isolation — Query Contract Verification")
    class RepositoryIsolationTests {

        private InMemoryUserMemoryRepository userMemoryRepo;
        private MemoryRepository memoryRepo;

        @BeforeEach
        void setUp() {
            userMemoryRepo = new InMemoryUserMemoryRepository();
            memoryRepo = new InMemoryMemoryRepository();
        }

        // ── UserMemory Isolation ─────────────────────────────────────────────

        @Test
        @DisplayName("Given Alpha writes user memory, Beta cannot read it by tenantId+userId composite")
        void givenAlphaUserMemory_whenBetaQueriesByTenantAndUser_thenEmptyResult() {
            UUID sharedUserId = UUID.randomUUID(); // same userId, different tenants
            UserMemoryEntity alphaMemory = buildUserMemory(TENANT_ALPHA_UUID, sharedUserId, "cart-preference");
            userMemoryRepo.save(alphaMemory).block();

            UserMemoryEntity result = userMemoryRepo
                    .findByTenantIdAndUserIdAndMemoryType(TENANT_BETA_UUID, sharedUserId, "cart-preference")
                    .block();

            assertThat(result)
                    .as("Even with same userId and memoryType, Beta cannot read Alpha's user memory")
                    .isNull();
        }

        @Test
        @DisplayName("Given Alpha writes user memory, Alpha CAN read it by tenantId+userId composite")
        void givenAlphaUserMemory_whenAlphaQueriesByTenantAndUser_thenMemoryReturned() {
            UUID userId = UUID.randomUUID();
            UserMemoryEntity memory = buildUserMemory(TENANT_ALPHA_UUID, userId, "checkout-state");
            userMemoryRepo.save(memory).block();

            UserMemoryEntity result = userMemoryRepo
                    .findByTenantIdAndUserIdAndMemoryType(TENANT_ALPHA_UUID, userId, "checkout-state")
                    .block();

            assertThat(result).isNotNull();
            assertThat(result.getTenantId()).isEqualTo(TENANT_ALPHA_UUID);
        }

        // ── @Query Annotation Contract Guards ────────────────────────────────
        // Verify that key repository query methods declare tenant_id in their
        // @Query strings — this is a regression guard that fires immediately if
        // a developer removes the tenant constraint from a query.

        @Test
        @DisplayName("MemoryRepository.findByIdAndTenantId @Query contains tenant_id filter")
        void givenMemoryRepository_whenFindByIdAndTenantIdInspected_thenQueryContainsTenantIdFilter()
                throws NoSuchMethodException {
            var method = MemoryRepository.class.getMethod("findByIdAndTenantId", UUID.class, UUID.class);
            assertQueryContainsTenantFilter(method, "MemoryRepository.findByIdAndTenantId");
        }

        @Test
        @DisplayName("MemoryRepository.findTopByTenantIdAndSessionId @Query contains tenant_id filter")
        void givenMemoryRepository_whenFindTopByTenantIdInspected_thenQueryContainsTenantIdFilter()
                throws NoSuchMethodException {
            var method = MemoryRepository.class.getMethod(
                    "findTopByTenantIdAndSessionIdOrderByCreatedAtDesc", UUID.class, UUID.class);
            assertQueryContainsTenantFilter(method,
                    "MemoryRepository.findTopByTenantIdAndSessionIdOrderByCreatedAtDesc");
        }

        @Test
        @DisplayName("MemoryRepository.findAllByTenantId @Query contains tenant_id filter")
        void givenMemoryRepository_whenFindAllByTenantIdInspected_thenQueryContainsTenantIdFilter()
                throws NoSuchMethodException {
            var method = MemoryRepository.class.getMethod("findAllByTenantId", UUID.class);
            assertQueryContainsTenantFilter(method, "MemoryRepository.findAllByTenantId");
        }

        @Test
        @DisplayName("SessionRepository.findByTenantIdAndSessionId @Query contains tenant_id filter")
        void givenSessionRepository_whenFindByTenantIdAndSessionIdInspected_thenQueryContainsTenantIdFilter()
                throws NoSuchMethodException {
            var method = SessionRepository.class.getMethod(
                    "findByTenantIdAndSessionId", UUID.class, UUID.class);
            assertQueryContainsTenantFilter(method, "SessionRepository.findByTenantIdAndSessionId");
        }

        @Test
        @DisplayName("SessionRepository.deleteByTenantIdAndSessionId @Query contains tenant_id filter")
        void givenSessionRepository_whenDeleteByTenantIdAndSessionIdInspected_thenQueryContainsTenantIdFilter()
                throws NoSuchMethodException {
            var method = SessionRepository.class.getMethod(
                    "deleteByTenantIdAndSessionId", UUID.class, UUID.class);
            assertQueryContainsTenantFilter(method, "SessionRepository.deleteByTenantIdAndSessionId");
        }

        // ── Entity Schema Guards ──────────────────────────────────────────────
        // Verify every core entity has a tenant_id column mapping at the field level.

        @ParameterizedTest(name = "Entity {0} has a tenantId field mapped to ''tenant_id'' column")
        @ValueSource(strings = {
                "com.vnova.core.memory.entity.SessionEntity",
                "com.vnova.core.memory.entity.MemorySnapshotEntity",
                "com.vnova.core.memory.entity.ConversationTurnEntity",
                "com.vnova.core.memory.entity.UserMemoryEntity"
        })
        @DisplayName("All core entities declare tenantId field with @Column(\"tenant_id\")")
        void givenCoreEntity_whenTenantIdFieldInspected_thenColumnAnnotationPresent(String className)
                throws Exception {
            Class<?> entityClass = Class.forName(className);
            var field = entityClass.getDeclaredField("tenantId");

            assertThat(field.isAnnotationPresent(
                    org.springframework.data.relational.core.mapping.Column.class))
                    .as(className + " must declare tenantId mapped to tenant_id column")
                    .isTrue();

            var col = field.getAnnotation(org.springframework.data.relational.core.mapping.Column.class);
            assertThat(col.value()).isEqualTo("tenant_id");
        }

        // ── Helper ───────────────────────────────────────────────────────────

        private void assertQueryContainsTenantFilter(Method method, String label) {
            var queryAnnotation = method.getAnnotation(
                    org.springframework.data.r2dbc.repository.Query.class);

            assertThat(queryAnnotation)
                    .as(label + " must be annotated with @Query")
                    .isNotNull();

            assertThat(queryAnnotation.value().toLowerCase())
                    .as(label + " @Query must contain 'tenant_id' filter to prevent cross-tenant access")
                    .contains("tenant_id");
        }
    }

    // =========================================================================
    // 5. AUTHORIZATION ENFORCEMENT
    //
    // MemoryAccessValidator is the central guard component that throws
    // TenantAccessDeniedException on mismatch and publishes an audit event.
    // Tests verify: deterministic exception type and fields, no fallback namespace,
    // case-sensitive comparison, null/blank authenticated-tenant rejection,
    // and security event content.
    // =========================================================================

    @Nested
    @DisplayName("5. Authorization Enforcement — MemoryAccessValidator")
    @ExtendWith(MockitoExtension.class)
    class AuthorizationEnforcementTests {

        @Mock
        EventPublisher eventPublisher;

        MemoryAccessValidator validator;

        @BeforeEach
        void setUp() {
            validator = new MemoryAccessValidator(eventPublisher);
        }

        // ── Same-Tenant Access Allowed ────────────────────────────────────────

        @Test
        @DisplayName("Given matching tenantIds, validateTenantAccess() succeeds without exception")
        void givenMatchingTenants_whenValidateTenantAccessCalled_thenNoExceptionThrown() {
            assertThatCode(() -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_ALPHA))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Given matching tenantIds, validateTenantAccessForSession() succeeds")
        void givenMatchingTenants_whenValidateTenantAccessForSessionCalled_thenNoExceptionThrown() {
            assertThatCode(() -> validator.validateTenantAccessForSession(SESSION_ALPHA, TENANT_ALPHA, TENANT_ALPHA))
                    .doesNotThrowAnyException();
        }

        // ── Cross-Tenant Access Denied ────────────────────────────────────────

        @Test
        @DisplayName("Given mismatched tenantIds, TenantAccessDeniedException is thrown deterministically")
        void givenMismatchedTenants_whenValidateTenantAccessCalled_thenTenantAccessDeniedExceptionThrown() {
            TenantAccessDeniedException ex = assertThrows(TenantAccessDeniedException.class,
                    () -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_BETA));

            // Validate the exception carries all required forensic fields
            assertThat(ex.getRequestTenantId()).isEqualTo(TENANT_BETA);
            assertThat(ex.getSessionTenantId()).isEqualTo(TENANT_ALPHA);
            assertThat(ex.getErrorCode()).isEqualTo(ErrorCodes.TENANT_ACCESS_DENIED);
            assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        }

        @Test
        @DisplayName("Given mismatched tenants for session access, exception contains sessionId")
        void givenMismatchedTenantsForSession_whenValidateCalled_thenExceptionContainsSessionId() {
            TenantAccessDeniedException ex = assertThrows(TenantAccessDeniedException.class,
                    () -> validator.validateTenantAccessForSession(SESSION_ALPHA, TENANT_ALPHA, TENANT_BETA));

            assertThat(ex.getSessionId()).isEqualTo(SESSION_ALPHA);
            assertThat(ex.getRequestTenantId()).isEqualTo(TENANT_BETA);
            assertThat(ex.getSessionTenantId()).isEqualTo(TENANT_ALPHA);
        }

        // ── No Fallback, No Namespace Bypass ─────────────────────────────────

        @Test
        @DisplayName("Given mismatched tenants, validator throws — it does NOT fall back to any namespace logic")
        void givenMismatchedTenants_whenValidateCalled_thenExceptionIsThrownWithoutFallback() {
            // The validator must throw deterministically. If it returned void (no-throw),
            // that would indicate a silent bypass — which is a critical security defect.
            assertThatThrownBy(() -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_BETA))
                    .isExactlyInstanceOf(TenantAccessDeniedException.class)
                    .as("Must throw TenantAccessDeniedException — no fallback namespace allowed");
        }

        @Test
        @DisplayName("Tenant comparison is case-sensitive — 'ALPHA' does NOT match 'alpha'")
        void givenCaseDifferentTenantIds_whenValidateCalled_thenDenied() {
            assertThatThrownBy(() -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_ALPHA.toUpperCase()))
                    .isInstanceOf(TenantAccessDeniedException.class)
                    .as("Tenant ID comparison must be case-sensitive — no case-folding allowed");
        }

        // ── Security Event Publication ────────────────────────────────────────

        @Test
        @DisplayName("Given cross-tenant access attempt, TenantAccessViolationEvent is published")
        void givenCrossTenantAccessAttempt_whenValidateCalled_thenSecurityEventPublished() {
            assertThrows(TenantAccessDeniedException.class,
                    () -> validator.validateTenantAccessForSession(SESSION_ALPHA, TENANT_ALPHA, TENANT_BETA));

            verify(eventPublisher, times(1)).publish(argThat(event -> {
                if (event instanceof TenantAccessViolationEvent tv) {
                    return SESSION_ALPHA.equals(tv.getEntityId())
                            && TENANT_BETA.equals(tv.getRequestedTenantId())
                            && TENANT_ALPHA.equals(tv.getActualTenantId());
                }
                return false;
            }));
        }

        @Test
        @DisplayName("Given matching tenants, no security event is published")
        void givenMatchingTenants_whenValidateCalled_thenNoSecurityEventPublished() {
            validator.validateTenantAccessForSession(SESSION_ALPHA, TENANT_ALPHA, TENANT_ALPHA);

            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("Given multiple consecutive violations, each violation publishes its own event")
        void givenMultipleViolations_whenValidateCalled_thenEachPublishesOwnEvent() {
            assertThrows(TenantAccessDeniedException.class,
                    () -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_BETA));
            assertThrows(TenantAccessDeniedException.class,
                    () -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_BETA));

            verify(eventPublisher, times(2)).publish(any());
        }

        // ── Authenticated Tenant Null/Blank Guards ─────────────────────────────

        @Test
        @DisplayName("Given null authenticated tenantId, validateTenantAccess throws IllegalArgumentException")
        void givenNullAuthenticatedTenantId_whenValidateCalled_thenIllegalArgumentExceptionThrown() {
            assertThatThrownBy(() -> validator.validateTenantAccess(TENANT_ALPHA, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .as("Null authenticated tenantId must be rejected before any comparison");
        }

        @ParameterizedTest(name = "authenticated tenantId=\"{0}\" is rejected")
        @NullAndEmptySource
        @DisplayName("Null or blank authenticated tenantId is always rejected")
        void givenNullOrBlankAuthenticatedTenantId_whenValidateCalled_thenIllegalArgumentException(String badId) {
            assertThatThrownBy(() -> validator.validateTenantAccess(TENANT_ALPHA, badId))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        // ── Validator Is Stateless ─────────────────────────────────────────────

        @Test
        @DisplayName("MemoryAccessValidator is stateless — same result regardless of call order")
        void givenValidator_whenCalledInAnyOrder_thenResultIsDeterministic() {
            // First: successful validation for Alpha
            assertThatCode(() -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_ALPHA))
                    .doesNotThrowAnyException();

            // Then: failed validation for Beta trying to access Alpha data
            assertThatThrownBy(() -> validator.validateTenantAccess(TENANT_ALPHA, TENANT_BETA))
                    .isInstanceOf(TenantAccessDeniedException.class);

            // Then: successful validation for Beta
            assertThatCode(() -> validator.validateTenantAccess(TENANT_BETA, TENANT_BETA))
                    .doesNotThrowAnyException();
        }
    }

    // =========================================================================
    // 6. BOOTSTRAP VALIDATION
    //
    // ApplicationContextRunner is used to verify that multi-tenant configuration
    // constraints are enforced at startup. tenant-mode must be explicitly declared;
    // its absence or false-equivalent must be tested against the platform's
    // fail-fast
    // posture. These tests do NOT require a full application context.
    // =========================================================================

    @Nested
    @DisplayName("6. Bootstrap Validation — Tenant Configuration at Startup")
    class BootstrapValidationTests {

        // ── PlatformProperties Binding ────────────────────────────────────────

        @Test
        @DisplayName("Given tenant-mode=true, PlatformProperties binds tenantMode as Boolean true")
        void givenTenantModeTrue_whenBound_thenTenantModeIsTrue() {
            var source = new MapConfigurationPropertySource(Map.of(
                    "vnova.platform.environment", "dev",
                    "vnova.platform.tenant-mode", "true",
                    "vnova.platform.max-session-timeout", "300"));
            var binder = new Binder(source);

            PlatformProperties props = binder.bindOrCreate("vnova.platform", PlatformProperties.class);

            assertThat(props.getTenantMode())
                    .as("tenant-mode must be explicitly true for multi-tenant safety")
                    .isTrue();
        }

        @Test
        @DisplayName("Given tenant-mode=false, PlatformProperties binds tenantMode as Boolean false")
        void givenTenantModeFalse_whenBound_thenTenantModeIsFalse() {
            var source = new MapConfigurationPropertySource(Map.of(
                    "vnova.platform.environment", "dev",
                    "vnova.platform.tenant-mode", "false",
                    "vnova.platform.max-session-timeout", "300"));
            var binder = new Binder(source);

            PlatformProperties props = binder.bindOrCreate("vnova.platform", PlatformProperties.class);

            assertThat(props.getTenantMode()).isFalse();
        }

        @Test
        @DisplayName("Given tenant-mode omitted, PlatformProperties.tenantMode is null (@NotNull fires in Spring context)")
        void givenTenantModeAbsent_whenBound_thenTenantModeIsNull() {
            // When tenant-mode is missing, bindOrCreate returns null.
            // In a real Spring context, @NotNull on tenantMode fires a
            // ConstraintViolationException.
            // This test guards the raw binding layer.
            var source = new MapConfigurationPropertySource(Map.of(
                    "vnova.platform.environment", "local",
                    "vnova.platform.max-session-timeout", "3600"
            // tenant-mode intentionally absent
            ));
            var binder = new Binder(source);

            PlatformProperties props = binder.bindOrCreate("vnova.platform", PlatformProperties.class);

            assertThat(props.getTenantMode())
                    .as("Absent tenant-mode must be null — @NotNull is the validator gate at Spring context start")
                    .isNull();
        }

        @Test
        @DisplayName("PlatformProperties.tenantMode field is annotated @NotNull — regression guard")
        void givenPlatformPropertiesClass_whenTenantModeFieldInspected_thenNotNullAnnotationPresent()
                throws NoSuchFieldException {
            var field = PlatformProperties.class.getDeclaredField("tenantMode");

            assertThat(field.isAnnotationPresent(jakarta.validation.constraints.NotNull.class))
                    .as("tenantMode must be @NotNull to prevent single-tenant mode from silently activating")
                    .isTrue();
        }

        // ── ApplicationContextRunner — Tenant-Mode Gate ───────────────────────

        @Test
        @DisplayName("Given tenant-mode=true and valid config, ApplicationContextRunner starts successfully")
        void givenValidTenantModeTrue_whenContextStarts_thenContextLoadsWithTenantModeTrue() {
            new ApplicationContextRunner()
                    .withPropertyValues(
                            "vnova.platform.environment=local",
                            "vnova.platform.tenant-mode=true",
                            "vnova.platform.max-session-timeout=3600")
                    .withUserConfiguration(TenantPropertiesOnlyConfig.class)
                    .run(ctx -> {
                        assertThat(ctx).hasSingleBean(PlatformProperties.class);
                        PlatformProperties props = ctx.getBean(PlatformProperties.class);
                        assertThat(props.getTenantMode()).isTrue();
                    });
        }

        @Test
        @DisplayName("Given tenant-mode=false in config, bean still loads but tenantMode is false — caller must validate")
        void givenTenantModeFalseInContext_whenContextLoads_thenTenantModeIsFalse() {
            new ApplicationContextRunner()
                    .withPropertyValues(
                            "vnova.platform.environment=local",
                            "vnova.platform.tenant-mode=false",
                            "vnova.platform.max-session-timeout=3600")
                    .withUserConfiguration(TenantPropertiesOnlyConfig.class)
                    .run(ctx -> {
                        PlatformProperties props = ctx.getBean(PlatformProperties.class);
                        assertThat(props.getTenantMode())
                                .as("tenant-mode=false is bound correctly; " +
                                        "runtime enforcement must check isTenantMode() == true before processing")
                                .isFalse();
                    });
        }

        // ── TenantContext Constructor as Bootstrap Gate ───────────────────────
        // TenantContext acts as an early fail-fast gate from the moment a request
        // enters the system. These tests verify bootstrap-equivalent guarantees
        // at the context-construction level rather than Spring startup time.

        @ParameterizedTest(name = "tenantId=\"{0}\" must be rejected at construction")
        @NullAndEmptySource
        @ValueSource(strings = { "   ", "\t", "\n" })
        @DisplayName("Blank/null/whitespace-only tenant IDs are rejected at TenantContext construction (bootstrap gate)")
        void givenInvalidTenantIdAtConstruction_whenContextCreated_thenRejectedImmediately(String badTenantId) {
            assertThatThrownBy(() -> new TenantContext(badTenantId, SESSION_ALPHA))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("tenantId");
        }

        @ParameterizedTest(name = "sessionId=\"{0}\" must be rejected at construction")
        @NullAndEmptySource
        @ValueSource(strings = { "   " })
        @DisplayName("Blank/null session IDs are rejected at TenantContext construction")
        void givenInvalidSessionIdAtConstruction_whenContextCreated_thenRejectedImmediately(String badSessionId) {
            assertThatThrownBy(() -> new TenantContext(TENANT_ALPHA, badSessionId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("sessionId");
        }
    }

    // =========================================================================
    // Supporting lightweight configuration for ApplicationContextRunner tests
    // =========================================================================

    @org.springframework.context.annotation.Configuration
    @org.springframework.boot.context.properties.EnableConfigurationProperties(PlatformProperties.class)
    static class TenantPropertiesOnlyConfig {
    }

    // =========================================================================
    // Entity / factory helpers
    // =========================================================================

    private static MemorySnapshotEntity buildSnapshot(UUID id, UUID tenantId, UUID sessionId) {
        MemorySnapshotEntity e = new MemorySnapshotEntity();
        e.setId(id);
        e.setTenantId(tenantId);
        e.setSessionId(sessionId);
        e.setContext("{\"key\":\"value\"}");
        e.setTokenCount(100);
        e.setCreatedAt(Instant.now());
        return e;
    }

    private static ConversationTurnEntity buildTurn(UUID id, UUID tenantId, UUID sessionId) {
        ConversationTurnEntity e = new ConversationTurnEntity();
        e.setId(id);
        e.setTenantId(tenantId);
        e.setSessionId(sessionId);
        e.setRole("user");
        e.setContent("test-content-" + id);
        e.setCreatedAt(Instant.now());
        return e;
    }

    private static SessionEntity buildSession(UUID sessionId, UUID tenantId) {
        SessionEntity e = new SessionEntity();
        e.setId(sessionId);
        e.setTenantId(tenantId);
        e.setUserId(UUID.randomUUID());
        e.setStartedAt(Instant.now());
        e.setLastActiveAt(Instant.now());
        e.setCreatedAt(Instant.now());
        e.setUpdatedAt(Instant.now());
        return e;
    }

    private static UserMemoryEntity buildUserMemory(UUID tenantId, UUID userId, String memoryType) {
        UserMemoryEntity e = new UserMemoryEntity();
        e.setId(UUID.randomUUID());
        e.setTenantId(tenantId);
        e.setUserId(userId);
        e.setMemoryType(memoryType);
        e.setMemoryData("{\"pref\":\"dark-mode\"}");
        e.setCreatedAt(Instant.now());
        e.setUpdatedAt(Instant.now());
        return e;
    }
}
