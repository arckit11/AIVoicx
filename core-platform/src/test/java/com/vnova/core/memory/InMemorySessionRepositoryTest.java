package com.vnova.core.memory;

import com.vnova.core.memory.entity.SessionEntity;
import com.vnova.core.memory.repository.InMemorySessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for InMemorySessionRepository (Reactive).
 */
class InMemorySessionRepositoryTest {

        private static final UUID S1 = UUID.fromString("10000000-0000-0000-0000-000000000001");
        private static final UUID T1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
        private static final UUID OLD_ID = UUID.fromString("10000000-0000-0000-0000-000000000010");
        private static final UUID RECENT_ID = UUID.fromString("10000000-0000-0000-0000-000000000020");
        private static final UUID DEL_ID = UUID.fromString("10000000-0000-0000-0000-00000000de11");

        private InMemorySessionRepository repository;

        @BeforeEach
        void setUp() {
                repository = new InMemorySessionRepository();
        }

        @Test
        void shouldSaveAndFindSession() {
                SessionEntity session = new SessionEntity();
                session.setId(S1);
                session.setTenantId(T1);
                repository.save(session).block();

                StepVerifier.create(repository.findById(S1))
                                .assertNext(found -> {
                                        assertEquals(S1, found.getId());
                                        assertEquals(T1, found.getTenantId());
                                })
                                .verifyComplete();
        }

        @Test
        void shouldReturnEmptyForUnknownSession() {
                StepVerifier.create(repository.findById(UUID.fromString("10000000-0000-0000-0000-ffffffffffff")))
                                .verifyComplete();
        }

        @Test
        void shouldIdentifyExpiredSessions() {
                Instant now = Instant.now();

                SessionEntity old = new SessionEntity();
                old.setId(OLD_ID);
                old.setTenantId(T1);
                old.setLastActiveAt(now.minus(10, ChronoUnit.MINUTES));
                repository.save(old).block();

                SessionEntity recent = new SessionEntity();
                recent.setId(RECENT_ID);
                recent.setTenantId(T1);
                recent.setLastActiveAt(now.minus(1, ChronoUnit.MINUTES));
                repository.save(recent).block();

                Instant threshold = now.minus(5, ChronoUnit.MINUTES);

                StepVerifier.create(repository.findExpiredSessionIdsByTenantId(T1, threshold).collectList())
                                .assertNext(ids -> {
                                        assertEquals(1, ids.size());
                                        assertTrue(ids.contains(OLD_ID));
                                        assertFalse(ids.contains(RECENT_ID));
                                })
                                .verifyComplete();
        }

        @Test
        void shouldDeleteSession() {
                SessionEntity session = new SessionEntity();
                session.setId(DEL_ID);
                repository.save(session).block();

                repository.deleteById(DEL_ID).block();

                StepVerifier.create(repository.findById(DEL_ID))
                                .verifyComplete();
        }
}
