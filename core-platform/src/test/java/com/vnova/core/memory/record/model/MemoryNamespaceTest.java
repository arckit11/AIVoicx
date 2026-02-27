package com.vnova.core.memory.record.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MemoryNamespaceTest {

    @Test
    void parsesThreeSegmentNamespace() {
        MemoryNamespace namespace = MemoryNamespace.parse("core:agent-a:session-1");
        assertEquals("core", namespace.service());
        assertEquals("agent-a", namespace.agent());
        assertEquals("session-1", namespace.session());
        assertNull(namespace.user());
        assertEquals("core:agent-a:session-1", namespace.canonical());
    }

    @Test
    void parsesFourSegmentNamespace() {
        MemoryNamespace namespace = MemoryNamespace.parse("core:agent-a:session-1:user-9");
        assertEquals("user-9", namespace.user());
        assertEquals("core:agent-a:session-1:user-9", namespace.canonical());
    }

    @Test
    void rejectsInvalidNamespaceFormat() {
        assertThrows(IllegalArgumentException.class, () -> MemoryNamespace.parse("too:short"));
        assertThrows(IllegalArgumentException.class, () -> MemoryNamespace.parse("bad segment:agent:session"));
    }
}
