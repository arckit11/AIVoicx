package com.vnova.core.memory.policy;

import com.vnova.contracts.memory.MemorySnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ContextPruningTriggerProtectedTest {

        private ContextPruningTrigger trigger;
        private ContextSizePolicy policy;

        @BeforeEach
        void setUp() {
                PruningProperties props = new PruningProperties();
                props.setMaxTokens(4000);
                props.setTriggerPercentage(80);
                policy = new ContextSizePolicy(props);

                TokenEstimator estimator = new HeuristicTokenEstimator();
                ProtectedContextKeys protectedKeys = new ProtectedContextKeys(new ProtectedContextProperties());

                // Use NoOpContextPruner — we only care about token counting
                trigger = new ContextPruningTrigger(policy, estimator, new NoOpContextPruner(), protectedKeys);
        }

        @Test
        void shouldExcludeProtectedKeysFromTokenCount() {
                Map<String, Object> context = Map.of(
                                "cartState", "{ items: ['shoe-a', 'shoe-b'] }",
                                "conversationTopic", "browsing shoes");

                MemorySnapshot snapshot = new MemorySnapshot(
                                "session-1",
                                List.of(new MemorySnapshot.TurnSummary("user", "message", "hello", Instant.now())),
                                context,
                                Map.of(),
                                Instant.now(),
                                null);

                int totalTokens = trigger.calculateTotalTokens(snapshot);

                // Build the expected prunable token count:
                // Only "conversationTopic" should count, not "cartState"
                TokenEstimator estimator = new HeuristicTokenEstimator();
                Map<String, Object> prunableOnly = Map.of("conversationTopic", "browsing shoes");
                int expectedPrunableMetadataTokens = estimator.estimate(prunableOnly.toString());
                int expectedTurnTokens = estimator.estimate("hello");
                int expectedTotal = expectedPrunableMetadataTokens + expectedTurnTokens;

                assertEquals(expectedTotal, totalTokens,
                                "Protected keys should be excluded from token calculation");
        }

        @Test
        void shouldNotTriggerPruningWhenOnlyProtectedKeysExceedThreshold() {
                // Build a snapshot where contextMetadata has lots of protected data
                // but minimal prunable data — should NOT trigger pruning
                String largeCartState = "x".repeat(10000); // Very large protected value
                Map<String, Object> context = Map.of(
                                "cartState", largeCartState,
                                "checkoutStage", "payment",
                                "conversationTopic", "hi");

                MemorySnapshot snapshot = new MemorySnapshot(
                                "session-1",
                                List.of(new MemorySnapshot.TurnSummary("user", "message", "hi", Instant.now())),
                                context,
                                Map.of(),
                                Instant.now(),
                                null);

                int totalTokens = trigger.calculateTotalTokens(snapshot);
                assertFalse(policy.needsPruning(totalTokens),
                                "Should not need pruning when only protected keys are large");
        }

        @Test
        void shouldCountTokensNormallyWhenNoProtectedKeys() {
                Map<String, Object> context = Map.of(
                                "conversationTopic", "shoes",
                                "lastSuggestion", "Nike Air Max");

                MemorySnapshot snapshot = new MemorySnapshot(
                                "session-1",
                                List.of(new MemorySnapshot.TurnSummary("user", "message", "show me shoes",
                                                Instant.now())),
                                context,
                                Map.of(),
                                Instant.now(),
                                null);

                TokenEstimator estimator = new HeuristicTokenEstimator();
                int expectedTokens = estimator.estimate("show me shoes") + estimator.estimate(context.toString());

                assertEquals(expectedTokens, trigger.calculateTotalTokens(snapshot));
        }
}
