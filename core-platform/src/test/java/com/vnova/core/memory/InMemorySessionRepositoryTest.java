package com.vnova.core.memory;

import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for InMemorySessionRepository.
 */
class InMemorySessionRepositoryTest {

    private InMemorySessionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemorySessionRepository();
    }

    @Test
    void shouldSaveAndFindSession() {
        SessionEntity session = new SessionEntity();
        session.setSessionId("s1");
        session.setUserId("user-1");
        session.setTenantId("tenant-1");

        repository.save(session);

        Optional<SessionEntity> found = repository.findBySessionId("s1");
        assertTrue(found.isPresent());
        assertEquals("user-1", found.get().getUserId());
        assertEquals("tenant-1", found.get().getTenantId());
    }

    @Test
    void shouldReturnEmptyForUnknownSession() {
        Optional<SessionEntity> found = repository.findBySessionId("unknown");
        assertTrue(found.isEmpty());
    }

    @Test
    void shouldUpdateExistingSession() {
        SessionEntity session = new SessionEntity();
        session.setSessionId("s2");
        session.setUserId("old-user");
        repository.save(session);

        // Update the same session
        session.setUserId("new-user");
        repository.save(session);

        Optional<SessionEntity> found = repository.findBySessionId("s2");
        assertTrue(found.isPresent());
        assertEquals("new-user", found.get().getUserId());
    }

    @Test
    void shouldInitializeFieldsOnSave() {
        SessionEntity session = new SessionEntity();
        session.setSessionId("s3");
        repository.save(session);

        Optional<SessionEntity> found = repository.findBySessionId("s3");
        assertTrue(found.isPresent());
        assertNotNull(found.get().getStartedAt(), "startedAt should be initialized");
        assertNotNull(found.get().getLastActiveAt(), "lastActiveAt should be initialized");
    }
}
