package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginAction;
import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.contracts.plugin.PluginResponseStatus;
import com.vnova.core.agent.AgentExecutionProperties;
import com.vnova.core.agent.AgentExecutionRunner;
import com.vnova.execution.plugin.PluginResponseBuilder;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginExecutorServiceTest {

    private PluginCommandValidator validator;
    private CommandSchemaValidator schemaValidator;
    private PluginExecutorService executorService;

    private final PluginActionHandler catalogHandler = new PluginActionHandler() {
        @Override
        public PluginAction supportedAction() {
            return PluginAction.CATALOG_SEARCH;
        }

        @Override
        public PluginResponse execute(PluginCommand command) {
            return new PluginResponseBuilder().buildSuccess(command, Map.of("stub", "catalog_result"));
        }
    };

    private final PluginActionHandler throwingHandler = new PluginActionHandler() {
        @Override
        public PluginAction supportedAction() {
            return PluginAction.CART_ADD;
        }

        @Override
        public PluginResponse execute(PluginCommand command) {
            throw new RuntimeException("Simulated handler failure");
        }
    };

    @BeforeEach
    void setUp() {
        PluginResponseBuilder responseBuilder = new PluginResponseBuilder();
        validator = new PluginCommandValidator(responseBuilder);
        schemaValidator = new CommandSchemaValidator(new PluginCommandSchemaRegistry(), responseBuilder);
        executorService = new PluginExecutorService(
                validator,
                schemaValidator,
                responseBuilder,
                List.of(catalogHandler, throwingHandler),
                runnerWithTimeout(10_000));
    }

    private PluginCommand commandWithPayload(PluginAction action, Map<String, Object> payload) {
        return new PluginCommand(action, payload, "session-1", "tenant-1", "corr-100", Instant.now());
    }

    @Test
    void validCommand_shouldReturnSuccessWithSameCorrelationId() {
        PluginResponse response = executorService.execute(
                commandWithPayload(PluginAction.CATALOG_SEARCH, Map.of("query", "test")));

        assertEquals(PluginResponseStatus.SUCCESS, response.status());
        assertEquals(PluginAction.CATALOG_SEARCH, response.action());
        assertEquals("corr-100", response.correlationId());
        assertNotNull(response.timestamp());
        assertNull(response.errorCode());
        assertNull(response.errorMessage());
        assertEquals("catalog_result", response.data().get("stub"));
    }

    @Test
    void invalidCommand_shouldReturnFailureWithoutCallingHandler() {
        PluginCommand cmd = new PluginCommand(
                PluginAction.CATALOG_SEARCH, Map.of("query", "x"), "s", "", "corr-200", Instant.now());

        PluginResponse response = executorService.execute(cmd);

        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertEquals("VALIDATION_ERROR", response.errorCode());
        assertEquals("corr-200", response.correlationId());
    }

    @Test
    void schemaValidationFailure_shouldReturnSchemaError() {
        PluginCommand cmd = commandWithPayload(PluginAction.CATALOG_SEARCH, Map.of());

        PluginResponse response = executorService.execute(cmd);

        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertEquals("SCHEMA_VALIDATION_ERROR", response.errorCode());
        assertTrue(response.errorMessage().contains("query"));
        assertEquals("corr-100", response.correlationId());
    }

    @Test
    void schemaValidationTypeFailure_shouldReturnSchemaError() {
        PluginCommand cmd = commandWithPayload(PluginAction.CART_ADD,
                Map.of("sku_id", "SKU-1", "quantity", "not-a-number"));

        PluginResponse response = executorService.execute(cmd);

        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertEquals("SCHEMA_VALIDATION_ERROR", response.errorCode());
        assertTrue(response.errorMessage().contains("Number"));
    }

    @Test
    void unknownAction_noHandler_shouldReturnFailure() {
        PluginCommand cmd = commandWithPayload(PluginAction.CART_VIEW, Map.of("session_id", "s1"));

        PluginResponse response = executorService.execute(cmd);

        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertEquals("UNKNOWN_ACTION", response.errorCode());
        assertEquals("corr-100", response.correlationId());
    }

    @Test
    void handlerException_shouldReturnExecutionError() {
        PluginCommand cmd = commandWithPayload(PluginAction.CART_ADD,
                Map.of("sku_id", "SKU-1", "quantity", 2));

        PluginResponse response = executorService.execute(cmd);

        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertEquals("EXECUTION_ERROR", response.errorCode());
        assertTrue(response.errorMessage().contains("Simulated handler failure"));
        assertEquals("corr-100", response.correlationId());
    }

    @Test
    void longRunningHandler_shouldReturnAgentTimeout() {
        PluginActionHandler slowHandler = new PluginActionHandler() {
            @Override
            public PluginAction supportedAction() {
                return PluginAction.CATALOG_SEARCH;
            }

            @Override
            public PluginResponse execute(PluginCommand command) {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                return new PluginResponseBuilder().buildSuccess(command, Map.of("stub", "too-late"));
            }
        };

        PluginResponseBuilder responseBuilder = new PluginResponseBuilder();
        executorService = new PluginExecutorService(
                validator,
                schemaValidator,
                responseBuilder,
                List.of(slowHandler, throwingHandler),
                runnerWithTimeout(25));

        PluginResponse response = executorService.execute(
                commandWithPayload(PluginAction.CATALOG_SEARCH, Map.of("query", "test")));

        assertEquals(PluginResponseStatus.FAILURE, response.status());
        assertEquals("AGENT_TIMEOUT", response.errorCode());
        assertTrue(response.errorMessage().contains("timed out after 25 ms"));
        assertEquals("corr-100", response.correlationId());
    }

    @Test
    void correlationIdAlwaysPropagated() {
        PluginResponse success = executorService.execute(
                commandWithPayload(PluginAction.CATALOG_SEARCH, Map.of("query", "test")));
        assertEquals("corr-100", success.correlationId());

        PluginCommand bad = new PluginCommand(
                null, Map.of(), "s", "t", "corr-300", Instant.now());
        PluginResponse failure = executorService.execute(bad);
        assertEquals("corr-300", failure.correlationId());

        PluginCommand schemaBad = commandWithPayload(PluginAction.ORDER_STATUS, Map.of());
        PluginResponse schemaFailure = executorService.execute(schemaBad);
        assertEquals("corr-100", schemaFailure.correlationId());
    }

    @Test
    void executeReactive_shouldReturnSuccessWithSameCorrelationId() {
        StepVerifier.create(executorService.executeReactive(
                        commandWithPayload(PluginAction.CATALOG_SEARCH, Map.of("query", "test"))))
                .assertNext(response -> {
                    assertEquals(PluginResponseStatus.SUCCESS, response.status());
                    assertEquals(PluginAction.CATALOG_SEARCH, response.action());
                    assertEquals("corr-100", response.correlationId());
                    assertEquals("catalog_result", response.data().get("stub"));
                })
                .verifyComplete();
    }

    @Test
    void executeReactive_timeout_shouldReturnAgentTimeout() {
        PluginActionHandler slowReactiveHandler = new PluginActionHandler() {
            @Override
            public PluginAction supportedAction() {
                return PluginAction.CATALOG_SEARCH;
            }

            @Override
            public PluginResponse execute(PluginCommand command) {
                throw new UnsupportedOperationException("Reactive path only");
            }

            @Override
            public Mono<PluginResponse> executeReactive(PluginCommand command) {
                return Mono.delay(Duration.ofMillis(200))
                        .map(ignored -> new PluginResponseBuilder().buildSuccess(command, Map.of("stub", "too-late")));
            }
        };

        PluginResponseBuilder responseBuilder = new PluginResponseBuilder();
        executorService = new PluginExecutorService(
                validator,
                schemaValidator,
                responseBuilder,
                List.of(slowReactiveHandler, throwingHandler),
                runnerWithTimeout(25));

        StepVerifier.create(executorService.executeReactive(
                        commandWithPayload(PluginAction.CATALOG_SEARCH, Map.of("query", "test"))))
                .assertNext(response -> {
                    assertEquals(PluginResponseStatus.FAILURE, response.status());
                    assertEquals("AGENT_TIMEOUT", response.errorCode());
                    assertTrue(response.errorMessage().contains("timed out after 25 ms"));
                    assertEquals("corr-100", response.correlationId());
                })
                .verifyComplete();
    }

    private AgentExecutionRunner runnerWithTimeout(long timeoutMs) {
        AgentExecutionProperties properties = new AgentExecutionProperties();
        properties.setExecutionTimeoutMs(timeoutMs);
        return new AgentExecutionRunner(properties);
    }
}
