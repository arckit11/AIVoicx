package com.vnova.ai.reasoning;

import com.vnova.contracts.memory.MemorySnapshot;
import com.vnova.contracts.memory.SessionContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PromptBuilder — verifies session context injection into
 * prompts.
 */
class PromptBuilderTest {

        private PromptBuilder promptBuilder;

        @BeforeEach
        void setUp() {
                promptBuilder = new PromptBuilder(new ConversationFormatter());
        }

        @Test
        void shouldBuildPromptWithoutMemory() {
                String prompt = promptBuilder.buildPrompt("Hello", null);

                assertTrue(prompt.contains("User: Hello"));
                assertTrue(prompt.contains("vNova"));
                assertFalse(prompt.contains("Session context:"));
        }

        @Test
        void shouldIncludeSessionContextInPrompt() {
                SessionContext ctx = SessionContext.of(
                                "session-123", "user-42", "tenant-abc",
                                Instant.now().minusSeconds(300), 5);

                MemorySnapshot memory = new MemorySnapshot(
                                "session-123", List.of(), Map.of(), Map.of(), null, ctx);

                String prompt = promptBuilder.buildPrompt("Hello", memory);

                assertTrue(prompt.contains("Session context:"), "Should have session context header");
                assertTrue(prompt.contains("Session ID: session-123"));
                assertTrue(prompt.contains("Tenant: tenant-abc"));
                assertTrue(prompt.contains("User: user-42"));
                assertTrue(prompt.contains("Turn count: 5"));
                assertTrue(prompt.contains("Session age: 5m"));
        }

        @Test
        void shouldHandleNullTenantAndUser() {
                SessionContext ctx = SessionContext.of(
                                "session-456", null, null,
                                Instant.now(), 0);

                MemorySnapshot memory = new MemorySnapshot(
                                "session-456", List.of(), Map.of(), Map.of(), null, ctx);

                String prompt = promptBuilder.buildPrompt("Hi", memory);

                assertTrue(prompt.contains("Session ID: session-456"));
                assertFalse(prompt.contains("Tenant:"), "Should not include Tenant when null");
                // "User:" appears in the user message line, so check specifically for context
                // user
                assertFalse(prompt.contains("- User:"), "Should not include User when null");
                assertTrue(prompt.contains("Turn count: 0"));
        }

        @Test
        void shouldIncludeConversationHistory() {
                SessionContext ctx = SessionContext.of("s1", null, null, Instant.now(), 2);

                var turns = List.of(
                                new MemorySnapshot.TurnSummary("user", "message", "Hi", Instant.now()),
                                new MemorySnapshot.TurnSummary("assistant", "message", "Hello!", Instant.now()));

                MemorySnapshot memory = new MemorySnapshot("s1", turns, Map.of(), Map.of(), null, ctx);

                String prompt = promptBuilder.buildPrompt("How are you?", memory);

                assertTrue(prompt.contains("Conversation history:"));
                assertTrue(prompt.contains("maintain context"),
                                "Should include continuity instruction");
                assertTrue(prompt.contains("user: Hi"));
                assertTrue(prompt.contains("assistant: Hello!"));
                assertTrue(prompt.contains("User: How are you?"));
        }

        @Test
        void shouldIncludeSessionContextBeforeHistory() {
                SessionContext ctx = SessionContext.of("s2", null, "t1", Instant.now(), 1);

                var turns = List.of(
                                new MemorySnapshot.TurnSummary("user", "message", "Hello", Instant.now()));

                MemorySnapshot memory = new MemorySnapshot("s2", turns, Map.of(), Map.of(), null, ctx);

                String prompt = promptBuilder.buildPrompt("Next", memory);

                int contextIdx = prompt.indexOf("Session context:");
                int historyIdx = prompt.indexOf("Conversation history:");

                assertTrue(contextIdx >= 0, "Should contain session context");
                assertTrue(historyIdx >= 0, "Should contain conversation history");
                assertTrue(contextIdx < historyIdx, "Session context should appear before conversation history");
        }

        // ── New tests for Task #7315: Memory Feedback Loop ──

        @Test
        void shouldIncludeActiveContextInPrompt() {
                Map<String, Object> contextMetadata = Map.of(
                                "currentProductId", "prod-123",
                                "lastCategory", "shoes");

                MemorySnapshot memory = new MemorySnapshot(
                                "s3", List.of(), contextMetadata, Map.of(), null, null);

                String prompt = promptBuilder.buildPrompt("Tell me about this product", memory);

                assertTrue(prompt.contains("Active context:"), "Should contain active context header");
                assertTrue(prompt.contains("currentProductId: prod-123"));
                assertTrue(prompt.contains("lastCategory: shoes"));
        }

        @Test
        void shouldOrderContextSectionsCorrectly() {
                SessionContext ctx = SessionContext.of("s4", null, "t1", Instant.now(), 1);

                var turns = List.of(
                                new MemorySnapshot.TurnSummary("user", "message", "Hello", Instant.now()));

                Map<String, Object> contextMetadata = Map.of("currentProductId", "prod-789");

                MemorySnapshot memory = new MemorySnapshot("s4", turns, contextMetadata, Map.of(), null, ctx);

                String prompt = promptBuilder.buildPrompt("Details", memory);

                int sessionIdx = prompt.indexOf("Session context:");
                int activeIdx = prompt.indexOf("Active context:");
                int historyIdx = prompt.indexOf("Conversation history:");

                assertTrue(sessionIdx >= 0, "Should contain session context");
                assertTrue(activeIdx >= 0, "Should contain active context");
                assertTrue(historyIdx >= 0, "Should contain conversation history");
                assertTrue(sessionIdx < activeIdx, "Session context before active context");
                assertTrue(activeIdx < historyIdx, "Active context before conversation history");
        }
}
