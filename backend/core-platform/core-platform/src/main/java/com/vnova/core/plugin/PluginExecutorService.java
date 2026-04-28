package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.agent.AgentExecutionProperties;
import com.vnova.core.agent.AgentExecutionRunner;
import com.vnova.core.agent.AgentExecutionTimeoutException;
import com.vnova.execution.plugin.PluginResponseBuilder;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

/**
 * Central plugin executor that enforces the Plugin Command/Response contract.
 *
 * <p>Pipeline:</p>
 * <ol>
 *   <li>Log command received (with correlationId)</li>
 *   <li>Validate command contract via {@link PluginCommandValidator}</li>
 *   <li>Validate payload schema via {@link CommandSchemaValidator}</li>
 *   <li>Route to matching {@link PluginActionHandler}</li>
 *   <li>Execute handler which returns a fully formed {@link PluginResponse}</li>
 *   <li>Log response returned (with correlationId)</li>
 * </ol>
 *
 * <p>All responses strictly follow the {@link PluginResponse} schema
 * and propagate the same {@code correlationId}.</p>
 */
@Service
public class PluginExecutorService {

    private static final Logger log = LoggerFactory.getLogger(PluginExecutorService.class);

    private final PluginCommandValidator validator;
    private final CommandSchemaValidator schemaValidator;
    private final PluginResponseBuilder responseBuilder;
    private final List<PluginActionHandler> handlers;
    private final AgentExecutionRunner agentExecutionRunner;

    public PluginExecutorService(PluginCommandValidator validator,
                                 CommandSchemaValidator schemaValidator,
                                 PluginResponseBuilder responseBuilder,
                                 List<PluginActionHandler> handlers) {
        this(validator, schemaValidator, responseBuilder, handlers,
                new AgentExecutionRunner(new AgentExecutionProperties()));
    }

    @Autowired
    public PluginExecutorService(PluginCommandValidator validator,
                                 CommandSchemaValidator schemaValidator,
                                 PluginResponseBuilder responseBuilder,
                                 List<PluginActionHandler> handlers,
                                 AgentExecutionRunner agentExecutionRunner) {
        this.validator = validator;
        this.schemaValidator = schemaValidator;
        this.responseBuilder = responseBuilder;
        this.handlers = handlers;
        this.agentExecutionRunner = agentExecutionRunner;
    }

    /**
     * Receives a {@link PluginCommand}, validates it, validates its payload schema,
     * routes to the appropriate handler, and returns a contract-compliant
     * {@link PluginResponse}.
     *
     * @param command the inbound plugin command
     * @return a {@link PluginResponse}; always non-null, always schema-compliant
     */
    public PluginResponse execute(PluginCommand command) {
        String cid = command != null ? command.correlationId() : "UNKNOWN";
        log.info("[correlationId={}] Plugin command received - action={}", cid,
                command != null ? command.action() : "null");

        PluginResponse earlyResponse = validate(command, cid).orElse(null);
        if (earlyResponse != null) {
            return earlyResponse;
        }

        PluginActionHandler matchingHandler = resolveHandler(command);
        if (matchingHandler == null) {
            log.error("[correlationId={}] No handler found for action={}", cid, command.action());
            PluginResponse noHandler = responseBuilder.buildFailure(
                    command, "UNKNOWN_ACTION",
                    "No handler registered for action: " + command.action());
            log.info("[correlationId={}] Returning FAILURE response", cid);
            return noHandler;
        }

        log.info("[correlationId={}] Executing action={} via agent={}", cid, command.action(),
                matchingHandler.agentId());

        PluginResponse response;
        try {
            response = agentExecutionRunner.execute(
                    matchingHandler.agentId(),
                    String.valueOf(command.action()),
                    () -> matchingHandler.execute(command));
        } catch (AgentExecutionTimeoutException ex) {
            log.warn("[correlationId={}] Handler timed out for action={}: {}",
                    cid, command.action(), ex.getMessage());
            PluginResponse errorResponse = responseBuilder.buildFailure(
                    command, "AGENT_TIMEOUT", ex.getMessage());
            log.info("[correlationId={}] Returning FAILURE response", cid);
            return errorResponse;
        } catch (Exception ex) {
            log.error("[correlationId={}] Handler threw exception for action={}: {}",
                    cid, command.action(), ex.getMessage(), ex);
            PluginResponse errorResponse = responseBuilder.buildFailure(
                    command, "EXECUTION_ERROR", ex.getMessage());
            log.info("[correlationId={}] Returning FAILURE response", cid);
            return errorResponse;
        }

        log.info("[correlationId={}] Action={} executed successfully - returning SUCCESS response",
                cid, command.action());
        return response;
    }

    public Mono<PluginResponse> executeReactive(PluginCommand command) {
        String cid = command != null ? command.correlationId() : "UNKNOWN";
        log.info("[correlationId={}] Reactive plugin command received - action={}", cid,
                command != null ? command.action() : "null");

        PluginResponse earlyResponse = validate(command, cid).orElse(null);
        if (earlyResponse != null) {
            return Mono.just(earlyResponse);
        }

        PluginActionHandler matchingHandler = resolveHandler(command);
        if (matchingHandler == null) {
            log.error("[correlationId={}] No handler found for action={}", cid, command.action());
            PluginResponse noHandler = responseBuilder.buildFailure(
                    command, "UNKNOWN_ACTION",
                    "No handler registered for action: " + command.action());
            log.info("[correlationId={}] Returning FAILURE response", cid);
            return Mono.just(noHandler);
        }

        log.info("[correlationId={}] Executing action={} reactively via agent={}", cid, command.action(),
                matchingHandler.agentId());

        return agentExecutionRunner.executeReactive(
                        matchingHandler.agentId(),
                        String.valueOf(command.action()),
                        () -> matchingHandler.executeReactive(command))
                .doOnSuccess(response -> log.info(
                        "[correlationId={}] Action={} executed successfully - returning SUCCESS response",
                        cid, command.action()))
                .onErrorResume(AgentExecutionTimeoutException.class, ex -> {
                    log.warn("[correlationId={}] Handler timed out for action={}: {}",
                            cid, command.action(), ex.getMessage());
                    PluginResponse errorResponse = responseBuilder.buildFailure(
                            command, "AGENT_TIMEOUT", ex.getMessage());
                    log.info("[correlationId={}] Returning FAILURE response", cid);
                    return Mono.just(errorResponse);
                })
                .onErrorResume(Exception.class, ex -> {
                    log.error("[correlationId={}] Handler threw exception for action={}: {}",
                            cid, command.action(), ex.getMessage(), ex);
                    PluginResponse errorResponse = responseBuilder.buildFailure(
                            command, "EXECUTION_ERROR", ex.getMessage());
                    log.info("[correlationId={}] Returning FAILURE response", cid);
                    return Mono.just(errorResponse);
                });
    }

    private Optional<PluginResponse> validate(PluginCommand command, String cid) {
        Optional<PluginResponse> validationError = validator.validate(command);
        if (validationError.isPresent()) {
            PluginResponse errorResponse = validationError.get();
            log.warn("[correlationId={}] Contract validation failed - errorCode={}, errorMessage={}",
                    cid, errorResponse.errorCode(), errorResponse.errorMessage());
            return validationError;
        }

        log.debug("[correlationId={}] Contract validation passed", cid);

        Optional<PluginResponse> schemaError = schemaValidator.validate(command);
        if (schemaError.isPresent()) {
            PluginResponse errorResponse = schemaError.get();
            log.warn("[correlationId={}] Schema validation failed - errorCode={}, errorMessage={}",
                    cid, errorResponse.errorCode(), errorResponse.errorMessage());
            return schemaError;
        }

        log.debug("[correlationId={}] Schema validation passed", cid);
        return Optional.empty();
    }

    private PluginActionHandler resolveHandler(PluginCommand command) {
        return handlers.stream()
                .filter(h -> h.supports(command))
                .findFirst()
                .orElse(null);
    }
}
