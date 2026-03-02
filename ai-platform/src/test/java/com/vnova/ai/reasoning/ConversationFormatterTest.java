package com.vnova.ai.reasoning;

import com.vnova.contracts.memory.MemorySnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for ConversationFormatter.
 */
class ConversationFormatterTest {

    private ConversationFormatter formatter;

    @BeforeEach
    void setUp() {
        formatter = new ConversationFormatter();
    }

    @Test
    void shouldReturnEmptyStringForNullMemory() {
        assertEquals("", formatter.format(null));
    }

    @Test
    void shouldReturnEmptyStringForEmptyTurns() {
        MemorySnapshot memory = MemorySnapshot.of("s1", List.of(), null, null);
        assertEquals("", formatter.format(memory));
    }

    @Test
    void shouldFormatSingleTurn() {
        var turns = List.of(
                new MemorySnapshot.TurnSummary("user", "message", "Hello", Instant.now()));

        MemorySnapshot memory = MemorySnapshot.of("s2", turns, null, null);
        String result = formatter.format(memory);

        assertEquals("user: Hello", result);
    }

    @Test
    void shouldFormatMultipleTurns() {
        var turns = List.of(
                new MemorySnapshot.TurnSummary("user", "message", "Hi", Instant.now()),
                new MemorySnapshot.TurnSummary("assistant", "message", "Hello!", Instant.now()));

        MemorySnapshot memory = MemorySnapshot.of("s3", turns, null, null);
        String result = formatter.format(memory);

        assertTrue(result.contains("user: Hi"));
        assertTrue(result.contains("assistant: Hello!"));
        assertEquals("user: Hi\nassistant: Hello!", result);
    }
}
