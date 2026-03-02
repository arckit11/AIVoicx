package com.vnova.core.memory.record.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.memory.record.api.CreateMemoryRecordRequest;
import com.vnova.core.memory.record.api.RollbackMemoryRecordRequest;
import com.vnova.core.memory.record.api.UpdateMemoryRecordRequest;
import com.vnova.core.memory.record.cache.MemoryReadCache;
import com.vnova.core.memory.record.config.MemoryRecordProperties;
import com.vnova.core.memory.record.crypto.MemoryEncryptionService;
import com.vnova.core.memory.record.exception.MemoryRecordConflictException;
import com.vnova.core.memory.record.exception.MemoryRecordNotFoundException;
import com.vnova.core.memory.record.metrics.MemoryRecordMetrics;
import com.vnova.core.memory.record.model.MemoryNamespace;
import com.vnova.core.memory.record.repository.InMemoryMemoryRecordRepository;
import com.vnova.core.memory.record.security.MemoryAuthorizationService;
import com.vnova.core.memory.record.validation.MemoryRecordRequestValidator;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class DefaultMemoryRecordServiceTest {

        private final ObjectMapper mapper = new ObjectMapper();
        private MemoryAuthorizationService authorizationService;
        private DefaultMemoryRecordService service;

        @BeforeEach
        void setUp() {
                MemoryRecordProperties properties = new MemoryRecordProperties();
                properties.setWriteRetryAttempts(0);

                authorizationService = Mockito.mock(MemoryAuthorizationService.class);
                when(authorizationService.assertReadAccess(any())).thenReturn(Mono.just("tenant-a"));
                when(authorizationService.assertWriteAccess(any())).thenReturn(Mono.just("tenant-a"));

                service = new DefaultMemoryRecordService(
                                new InMemoryMemoryRecordRepository(),
                                new MemoryEncryptionService(properties),
                                new MemoryRecordRequestValidator(properties),
                                authorizationService,
                                new MemoryRecordMetrics(new SimpleMeterRegistry()),
                                new MemoryReadCache(properties),
                                properties,
                                ObservationRegistry.create(),
                                mapper,
                                "core-platform");
        }

        @Test
        void createReadUpdateFlowMaintainsVersions() throws Exception {
                var created = service.create(new CreateMemoryRecordRequest(
                                null,
                                "core-platform",
                                "agent-a",
                                "session-1",
                                "user-1",
                                "order-context",
                                mapper.readTree("{\"intent\":\"buy\"}"),
                                300,
                                Map.of("source", "test"),
                                "tester",
                                "idem-1")).block();

                assertEquals(1L, created.version());
                assertEquals("buy", created.value().get("intent").asText());

                var updated = service.update("core-platform:agent-a:session-1:user-1", "order-context",
                                new UpdateMemoryRecordRequest(1L, mapper.readTree("{\"intent\":\"checkout\"}"), 300,
                                                Map.of(), "tester",
                                                "idem-2"))
                                .block();

                assertEquals(2L, updated.version());
                assertEquals("checkout", updated.value().get("intent").asText());
        }

        @Test
        void rejectsStaleOptimisticVersion() throws Exception {
                service.create(new CreateMemoryRecordRequest(
                                null,
                                "core-platform",
                                "agent-a",
                                "session-2",
                                "user-1",
                                "k1",
                                mapper.readTree("{\"a\":1}"),
                                300,
                                Map.of(),
                                "tester",
                                null)).block();

                assertThrows(MemoryRecordConflictException.class, () -> service
                                .update("core-platform:agent-a:session-2:user-1", "k1",
                                                new UpdateMemoryRecordRequest(99L, mapper.readTree("{\"a\":2}"), 300,
                                                                Map.of(), "tester", null))
                                .block());
        }

        @Test
        void rollbackCreatesNewVersionFromHistory() throws Exception {
                service.create(new CreateMemoryRecordRequest(
                                null, "core-platform", "agent-a", "session-3", "user-1", "k1",
                                mapper.readTree("{\"state\":\"v1\"}"), 300, Map.of(), "tester", null)).block();
                service.update("core-platform:agent-a:session-3:user-1", "k1",
                                new UpdateMemoryRecordRequest(1L, mapper.readTree("{\"state\":\"v2\"}"), 300, Map.of(),
                                                "tester", null))
                                .block();

                var rolledBack = service.rollback("core-platform:agent-a:session-3:user-1", "k1",
                                new RollbackMemoryRecordRequest(1L, "tester"))
                                .block();

                assertEquals(3L, rolledBack.version());
                assertEquals("v1", rolledBack.value().get("state").asText());
        }

        @Test
        void softDeleteMakesLatestRecordUnreadable() throws Exception {
                service.create(new CreateMemoryRecordRequest(
                                null, "core-platform", "agent-a", "session-4", "user-1", "k1",
                                mapper.readTree("{\"x\":1}"), 300, Map.of(), "tester", null)).block();

                service.softDelete("core-platform:agent-a:session-4:user-1", "k1", 1L, "tester", "cleanup").block();

                assertThrows(MemoryRecordNotFoundException.class,
                                () -> service.get("core-platform:agent-a:session-4:user-1", "k1", null).block());
        }
}
