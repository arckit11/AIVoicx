package com.vnova.core.plugin;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.vnova.contracts.plugin.PluginCommand;
import com.vnova.contracts.plugin.PluginResponse;
import com.vnova.core.agent.AgentExecutionProperties;
import com.vnova.core.agent.AgentExecutionRunner;
import com.vnova.core.agent.AgentExecutionTimeoutException;
import com.vnova.execution.plugin.PluginResponseBuilder;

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

    public PluginResponse execute(PluginCommand command) {
        String cid = command != null ? command.correlationId() : "UNKNOWN";
        log.info("[correlationId={}] Plugin command received action={}", cid, command != null ? command.action() : "null");

        Optional<PluginResponse> validationError = validator.validate(command);
        if (validationError.isPresent()) {
            PluginResponse errorResponse = validationError.get();
            log.warn("[correlationId={}] Contract validation failed errorCode={}, errorMessage={}",
                    cid, errorResponse.errorCode(), errorResponse.errorMessage());
            return errorResponse;
        }

        Optional<PluginResponse> schemaError = schemaValidator.validate(command);
        if (schemaError.isPresent()) {
            PluginResponse errorResponse = schemaError.get();
            log.warn("[correlationId={}] Schema validation failed errorCode={}, errorMessage={}",
                    cid, errorResponse.errorCode(), errorResponse.errorMessage());
            return errorResponse;
        }

        PluginActionHandler matchingHandler = handlers.stream()
                .filter(h -> h.supports(command))
                .findFirst()
                .orElse(null);

        if (matchingHandler == null) {
            log.error("[correlationId={}] No handler found for action={}", cid, command.action());
            return responseBuilder.buildFailure(
                    command,
                    "UNKNOWN_ACTION",
                    "No handler registered for action: " + command.action());
        }

        try {
            return agentExecutionRunner.execute(
                    matchingHandler.agentId(),
                    String.valueOf(command.action()),
                    () -> matchingHandler.execute(command));
        } catch (AgentExecutionTimeoutException ex) {
            log.warn("[correlationId={}] Handler timed out for action={}: {}", cid, command.action(), ex.getMessage());
            return responseBuilder.buildFailure(command, "AGENT_TIMEOUT", ex.getMessage());
        } catch (Exception ex) {
            log.error("[correlationId={}] Handler threw exception for action={}: {}", cid, command.action(), ex.getMessage(), ex);
            return responseBuilder.buildFailure(command, "EXECUTION_ERROR", ex.getMessage());
        }
    }
}
