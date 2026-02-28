package com.vnova.core.memory.policy;

import com.vnova.contracts.memory.MemorySnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for context pruning behavior.
 * <p>
 * Uses the real {@link HeuristicTokenEstimator} (no mocking) and a
 * deterministic {@link DeterministicSummarizerStub} that replaces the
 * oldest turns with a single condensed "[SUMMARY]" turn.
 * <p>
 * Token estimation rule: 1 character ≈ 0.25 tokens.
 */
class ContextPruningBehaviorTest {

        /** How many chars = 1 token (inverse of HeuristicTokenEstimator ratio). */
        private static final int CHARS_PER_TOKEN = 4;

        private TokenEstimator tokenEstimator;
        private ProtectedContextKeys protectedKeys;
        private PruningProperties policyProps;
        private ContextSizePolicy policy;

        @BeforeEach
        void setUp() {
                tokenEstimator = new HeuristicTokenEstimator();
                protectedKeys = new ProtectedContextKeys(new ProtectedContextProperties());
        }

        // ─────────────────────────────────────────────────────────
        // Helpers
        // ─────────────────────────────────────────────────────────

        /** Creates text that results in exactly {@code tokenCount} tokens. */
        private String textOfTokens(int tokenCount) {
                return "x".repeat(tokenCount * CHARS_PER_TOKEN);
        }

        /** Builds a turn with content sized to the given token count. */
        private MemorySnapshot.TurnSummary turn(String role, int tokenCount, Instant ts) {
                return new MemorySnapshot.TurnSummary(role, "message", textOfTokens(tokenCount), ts);
        }

        private MemorySnapshot snapshot(String sessionId, List<MemorySnapshot.TurnSummary> turns,
                        Map<String, Object> contextMetadata) {
                return new MemorySnapshot(sessionId, turns, contextMetadata, Map.of(), Instant.now(), null);
        }

        /**
         * Creates a trigger wired with the real estimator and a given pruner.
         * Policy: max 100 tokens, safe margin 80 % → pruning triggers at ≥ 80 tokens.
         */
        private ContextPruningTrigger triggerWith(ContextPruner pruner, int maxTokens, int safeMarginPct) {
                policyProps = new PruningProperties();
                policyProps.setMaxTokens(maxTokens);
                policyProps.setTriggerPercentage(safeMarginPct);
                policy = new ContextSizePolicy(policyProps);

                return new ContextPruningTrigger(policy, tokenEstimator, pruner, protectedKeys);
        }

        // ─────────────────────────────────────────────────────────
        // 1. Conversation exceeds token threshold → pruning triggered
        // ─────────────────────────────────────────────────────────

        @Test
        void shouldTriggerPruningWhenTokenThresholdExceeded() {
                AtomicInteger pruneCallCount = new AtomicInteger(0);
                AtomicInteger requestedTokensToPrune = new AtomicInteger(0);

                ContextPruner spy = (sessionId, snap, tokensToPrune) -> {
                        pruneCallCount.incrementAndGet();
                        requestedTokensToPrune.set(tokensToPrune);
                        return Mono.empty();
                };

                // Max 100 tokens, safe margin 80% → threshold = 80 tokens
                ContextPruningTrigger trigger = triggerWith(spy, 100, 80);

                // Build snapshot with 90 tokens of turn content → exceeds 80 threshold
                List<MemorySnapshot.TurnSummary> turns = List.of(
                                turn("user", 45, Instant.now()),
                                turn("assistant", 45, Instant.now()));

                MemorySnapshot snap = snapshot("session-1", turns, Map.of());

                StepVerifier.create(trigger.evaluateAndPrune(snap))
                                .assertNext(result -> {
                                        assertEquals(1, pruneCallCount.get(), "Pruner should be called once");
                                        assertTrue(requestedTokensToPrune.get() > 0,
                                                        "Should request positive tokens to prune");
                                        // tokensToPrune = current(90) - threshold(80) + 1 = 11
                                        assertEquals(11, requestedTokensToPrune.get());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldNotTriggerPruningBelowThreshold() {
                AtomicInteger pruneCallCount = new AtomicInteger(0);

                ContextPruner spy = (sessionId, snap, tokensToPrune) -> {
                        pruneCallCount.incrementAndGet();
                        return Mono.empty();
                };

                ContextPruningTrigger trigger = triggerWith(spy, 100, 80);

                // Build snapshot with 50 tokens — well below 80 threshold
                List<MemorySnapshot.TurnSummary> turns = List.of(
                                turn("user", 25, Instant.now()),
                                turn("assistant", 25, Instant.now()));

                MemorySnapshot snap = snapshot("session-1", turns, Map.of());

                StepVerifier.create(trigger.evaluateAndPrune(snap))
                                .assertNext(result -> assertEquals(0, pruneCallCount.get(),
                                                "Pruner should NOT be called below threshold"))
                                .verifyComplete();
        }

        // ─────────────────────────────────────────────────────────
        // 2. Only oldest messages summarized
        // ─────────────────────────────────────────────────────────

        @Test
        void shouldSummarizeOnlyOldestMessages() {
                AtomicReference<MemorySnapshot> capturedSnapshot = new AtomicReference<>();
                AtomicInteger capturedTokensToPrune = new AtomicInteger();

                ContextPruner capturePruner = (sessionId, snap, tokensToPrune) -> {
                        capturedSnapshot.set(snap);
                        capturedTokensToPrune.set(tokensToPrune);
                        return Mono.empty();
                };

                ContextPruningTrigger trigger = triggerWith(capturePruner, 100, 80);

                Instant t1 = Instant.parse("2026-01-01T00:00:00Z");
                Instant t2 = Instant.parse("2026-01-01T00:01:00Z");
                Instant t3 = Instant.parse("2026-01-01T00:02:00Z");
                Instant t4 = Instant.parse("2026-01-01T00:03:00Z");

                // 4 turns, 25 tokens each = 100 total → exceeds 80 threshold
                List<MemorySnapshot.TurnSummary> turns = List.of(
                                turn("user", 25, t1), // oldest
                                turn("assistant", 25, t2), // 2nd oldest
                                turn("user", 25, t3), // recent
                                turn("assistant", 25, t4)); // most recent

                MemorySnapshot snap = snapshot("session-1", turns, Map.of());

                StepVerifier.create(trigger.evaluateAndPrune(snap))
                                .assertNext(result -> {
                                        // Verify the pruner received the full snapshot
                                        assertNotNull(capturedSnapshot.get());
                                        assertEquals(4, capturedSnapshot.get().recentTurns().size());
                                        // tokensToPrune = 100 - 80 + 1 = 21 → ~1 turn's worth (25 tokens)
                                        assertEquals(21, capturedTokensToPrune.get(),
                                                        "Should request pruning of tokens exceeding threshold");
                                })
                                .verifyComplete();
        }

        // ─────────────────────────────────────────────────────────
        // 3. Recent messages preserved
        // ─────────────────────────────────────────────────────────

        @Test
        void shouldPreserveRecentMessagesAfterPruning() {
                // This test uses DeterministicSummarizerStub which replaces
                // the oldest turns (covering the excess tokens) with a short summary
                DeterministicSummarizerStub stubPruner = new DeterministicSummarizerStub(tokenEstimator);

                ContextPruningTrigger trigger = triggerWith(stubPruner, 100, 80);

                Instant t1 = Instant.parse("2026-01-01T00:00:00Z");
                Instant t2 = Instant.parse("2026-01-01T00:01:00Z");
                Instant t3 = Instant.parse("2026-01-01T00:02:00Z");
                Instant t4 = Instant.parse("2026-01-01T00:03:00Z");

                List<MemorySnapshot.TurnSummary> turns = new ArrayList<>(List.of(
                                turn("user", 25, t1),
                                turn("assistant", 25, t2),
                                turn("user", 25, t3),
                                turn("assistant", 25, t4)));

                MemorySnapshot snap = snapshot("session-1", turns, Map.of());

                StepVerifier.create(trigger.evaluateAndPrune(snap))
                                .assertNext(result -> {
                                        // After pruning, the stub replaces oldest turns with a short summary.
                                        // The most recent turns (t3, t4) should still be present.
                                        MemorySnapshot pruned = stubPruner.getResultSnapshot();
                                        assertNotNull(pruned, "Stub should produce a result snapshot");

                                        // The summary turn should exist at the beginning
                                        assertTrue(pruned.recentTurns().get(0).type().equals("summary"),
                                                        "First turn should be a summary");

                                        // Recent turns should be preserved — check by timestamp
                                        List<MemorySnapshot.TurnSummary> recentTurns = pruned.recentTurns().stream()
                                                        .filter(t -> !"summary".equals(t.type()))
                                                        .toList();
                                        assertTrue(recentTurns.stream().anyMatch(t -> t.timestamp().equals(t3)),
                                                        "Turn at t3 should be preserved");
                                        assertTrue(recentTurns.stream().anyMatch(t -> t.timestamp().equals(t4)),
                                                        "Turn at t4 should be preserved");
                                })
                                .verifyComplete();
        }

        // ─────────────────────────────────────────────────────────
        // 4. Token count reduced after pruning
        // ─────────────────────────────────────────────────────────

        @Test
        void shouldReduceTokenCountAfterPruning() {
                DeterministicSummarizerStub stubPruner = new DeterministicSummarizerStub(tokenEstimator);

                ContextPruningTrigger trigger = triggerWith(stubPruner, 100, 80);

                // 4 turns × 25 tokens = 100 total
                List<MemorySnapshot.TurnSummary> turns = new ArrayList<>(List.of(
                                turn("user", 25, Instant.now()),
                                turn("assistant", 25, Instant.now()),
                                turn("user", 25, Instant.now()),
                                turn("assistant", 25, Instant.now())));

                MemorySnapshot snap = snapshot("session-1", turns, Map.of());
                int tokensBefore = trigger.calculateTotalTokens(snap);

                StepVerifier.create(trigger.evaluateAndPrune(snap))
                                .assertNext(result -> {
                                        MemorySnapshot pruned = stubPruner.getResultSnapshot();
                                        assertNotNull(pruned);
                                        int tokensAfter = trigger.calculateTotalTokens(pruned);

                                        assertTrue(tokensAfter < tokensBefore,
                                                        "Token count should decrease: before=" + tokensBefore
                                                                        + ", after=" + tokensAfter);
                                        assertTrue(tokensAfter <= policy.getSafeMarginTokenThreshold(),
                                                        "Token count should be at or below safe margin (" +
                                                                        policy.getSafeMarginTokenThreshold() + "), was "
                                                                        + tokensAfter);
                                })
                                .verifyComplete();
        }

        // ─────────────────────────────────────────────────────────
        // 5. Protected segments remain intact
        // ─────────────────────────────────────────────────────────

        @Test
        void shouldNotCountProtectedSegmentsTowardThreshold() {
                AtomicInteger pruneCallCount = new AtomicInteger(0);
                ContextPruner spy = (sessionId, snap, tokensToPrune) -> {
                        pruneCallCount.incrementAndGet();
                        return Mono.empty();
                };

                ContextPruningTrigger trigger = triggerWith(spy, 100, 80);

                // 30 tokens of conversation + large protected metadata
                List<MemorySnapshot.TurnSummary> turns = List.of(
                                turn("user", 15, Instant.now()),
                                turn("assistant", 15, Instant.now()));

                // Protected keys hold lots of data but should NOT count
                Map<String, Object> context = new LinkedHashMap<>();
                context.put("cartState", textOfTokens(200)); // protected → excluded
                context.put("checkoutStage", textOfTokens(100)); // protected → excluded
                context.put("paymentIntent", textOfTokens(50)); // protected → excluded
                context.put("conversationTopic", textOfTokens(10)); // prunable → counted

                MemorySnapshot snap = snapshot("session-1", turns, context);

                int calculatedTokens = trigger.calculateTotalTokens(snap);

                // Only 30 (turns) + ~prunable context tokens should count
                // 350 tokens of protected data should be completely excluded
                assertTrue(calculatedTokens < 100,
                                "Protected tokens should be excluded. Calculated: " + calculatedTokens);

                StepVerifier.create(trigger.evaluateAndPrune(snap))
                                .assertNext(result -> assertEquals(0, pruneCallCount.get(),
                                                "Should NOT trigger pruning — only protected data is large"))
                                .verifyComplete();
        }

        @Test
        void shouldPreserveProtectedMetadataAfterPruning() {
                DeterministicSummarizerStub stubPruner = new DeterministicSummarizerStub(tokenEstimator);

                ContextPruningTrigger trigger = triggerWith(stubPruner, 100, 80);

                Map<String, Object> context = new LinkedHashMap<>();
                context.put("cartState", List.of("item-1", "item-2"));
                context.put("orderConfirmation", "order-12345");
                context.put("systemFlags", Map.of("vip", true));

                // 4 turns × 25 tokens = 100 → exceeds 80 threshold
                List<MemorySnapshot.TurnSummary> turns = new ArrayList<>(List.of(
                                turn("user", 25, Instant.now()),
                                turn("assistant", 25, Instant.now()),
                                turn("user", 25, Instant.now()),
                                turn("assistant", 25, Instant.now())));

                MemorySnapshot snap = snapshot("session-1", turns, context);

                StepVerifier.create(trigger.evaluateAndPrune(snap))
                                .assertNext(result -> {
                                        MemorySnapshot pruned = stubPruner.getResultSnapshot();
                                        assertNotNull(pruned);

                                        // Context metadata must be fully preserved — pruning only affects turns
                                        assertEquals(context, pruned.contextMetadata(),
                                                        "Protected context metadata should survive pruning");
                                        assertTrue(pruned.contextMetadata().containsKey("cartState"));
                                        assertTrue(pruned.contextMetadata().containsKey("orderConfirmation"));
                                        assertTrue(pruned.contextMetadata().containsKey("systemFlags"));
                                })
                                .verifyComplete();
        }

        // ─────────────────────────────────────────────────────────
        // 6. Repeated pruning does not corrupt history
        // ─────────────────────────────────────────────────────────

        @Test
        void shouldNotCorruptHistoryAfterRepeatedPruning() {
                DeterministicSummarizerStub stubPruner = new DeterministicSummarizerStub(tokenEstimator);

                // Tight budget: max 60 tokens, safe margin 80% → threshold = 48
                ContextPruningTrigger trigger = triggerWith(stubPruner, 60, 80);

                Map<String, Object> context = Map.of("cartState", "active");

                // Round 1: 4 turns × 15 tokens = 60 → exceeds 48
                Instant base = Instant.parse("2026-01-01T00:00:00Z");
                List<MemorySnapshot.TurnSummary> turns = new ArrayList<>(List.of(
                                turn("user", 15, base),
                                turn("assistant", 15, base.plusSeconds(60)),
                                turn("user", 15, base.plusSeconds(120)),
                                turn("assistant", 15, base.plusSeconds(180))));

                MemorySnapshot snap1 = snapshot("session-1", turns, context);

                StepVerifier.create(trigger.evaluateAndPrune(snap1))
                                .expectNextCount(1)
                                .verifyComplete();

                MemorySnapshot afterRound1 = stubPruner.getResultSnapshot();
                assertNotNull(afterRound1);

                // Verify structural integrity after round 1
                assertFalse(afterRound1.recentTurns().isEmpty(), "Should have turns after round 1");
                assertTrue(afterRound1.recentTurns().stream()
                                .allMatch(t -> t.content() != null && !t.content().isEmpty()),
                                "All turns should have non-empty content after round 1");
                assertTrue(afterRound1.recentTurns().stream()
                                .allMatch(t -> t.role() != null && !t.role().isEmpty()),
                                "All turns should have non-empty roles after round 1");
                assertEquals("session-1", afterRound1.sessionId());
                assertEquals(context, afterRound1.contextMetadata(),
                                "Context metadata should be intact after round 1");

                // Round 2: Simulate adding new turns to the pruned result, causing another
                // overflow
                List<MemorySnapshot.TurnSummary> round2Turns = new ArrayList<>(afterRound1.recentTurns());
                round2Turns.add(turn("user", 20, base.plusSeconds(240)));
                round2Turns.add(turn("assistant", 20, base.plusSeconds(300)));

                MemorySnapshot snap2 = snapshot("session-1", round2Turns, context);
                stubPruner.reset();

                StepVerifier.create(trigger.evaluateAndPrune(snap2))
                                .expectNextCount(1)
                                .verifyComplete();

                MemorySnapshot afterRound2 = stubPruner.getResultSnapshot();
                assertNotNull(afterRound2, "Should have result after round 2");

                // Structural integrity after round 2
                assertFalse(afterRound2.recentTurns().isEmpty(),
                                "Should have turns after round 2");
                assertTrue(afterRound2.recentTurns().stream()
                                .allMatch(t -> t.content() != null && !t.content().isEmpty()),
                                "All turns should have non-empty content after round 2");
                assertTrue(afterRound2.recentTurns().stream()
                                .allMatch(t -> t.timestamp() != null),
                                "All turns should have timestamps after round 2");
                assertEquals("session-1", afterRound2.sessionId());
                assertEquals(context, afterRound2.contextMetadata(),
                                "Context metadata should be intact after round 2");

                // Token count should be manageable after two rounds
                int tokensAfterRound2 = trigger.calculateTotalTokens(afterRound2);
                assertTrue(tokensAfterRound2 <= policy.getSafeMarginTokenThreshold(),
                                "Should be within safe margin after two pruning rounds: " + tokensAfterRound2);
        }

        // ─────────────────────────────────────────────────────────
        // Deterministic Summarizer Stub
        // ─────────────────────────────────────────────────────────

        /**
         * A deterministic {@link ContextPruner} stub that simulates summarization:
         * <ol>
         * <li>Walks from the oldest turn, accumulating tokens until
         * {@code tokensToPrune} is covered.</li>
         * <li>Replaces those turns with a single condensed "[SUMMARY]" turn
         * whose content is deliberately short to reduce token count.</li>
         * <li>Preserves all remaining (recent) turns and contextMetadata
         * unchanged.</li>
         * </ol>
         */
        static class DeterministicSummarizerStub implements ContextPruner {

                private final TokenEstimator estimator;
                private MemorySnapshot resultSnapshot;

                DeterministicSummarizerStub(TokenEstimator estimator) {
                        this.estimator = estimator;
                }

                @Override
                public Mono<Void> prune(String sessionId, MemorySnapshot snapshot, int tokensToPrune) {
                        List<MemorySnapshot.TurnSummary> turns = snapshot.recentTurns();
                        if (turns.isEmpty()) {
                                resultSnapshot = snapshot;
                                return Mono.empty();
                        }

                        // Walk oldest-first, accumulate tokens to cover the pruning budget
                        int accumulated = 0;
                        int boundary = 0;
                        for (int i = 0; i < turns.size(); i++) {
                                accumulated += estimator.estimate(turns.get(i).content());
                                boundary = i + 1;
                                if (accumulated >= tokensToPrune) {
                                        break;
                                }
                        }

                        // Build the condensed summary of the removed turns
                        Instant summaryTimestamp = turns.get(boundary - 1).timestamp();
                        MemorySnapshot.TurnSummary summaryTurn = new MemorySnapshot.TurnSummary(
                                        "system", "summary", "[SUMMARY]", summaryTimestamp);

                        // Assemble: summary + remaining recent turns
                        List<MemorySnapshot.TurnSummary> result = new ArrayList<>();
                        result.add(summaryTurn);
                        if (boundary < turns.size()) {
                                result.addAll(turns.subList(boundary, turns.size()));
                        }

                        resultSnapshot = new MemorySnapshot(
                                        snapshot.sessionId(),
                                        result,
                                        snapshot.contextMetadata(),
                                        snapshot.userMetadata(),
                                        snapshot.snapshotTimestamp(),
                                        snapshot.sessionContext());

                        return Mono.empty();
                }

                MemorySnapshot getResultSnapshot() {
                        return resultSnapshot;
                }

                void reset() {
                        resultSnapshot = null;
                }
        }
}
