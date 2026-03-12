package com.vnova.core.decision.execution;

import com.vnova.contracts.execution.ExecutionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

/**
 * Safe default execution gateway used when no external execution adapter is wired.
 */
@Component
@ConditionalOnMissingBean(ExecutionGateway.class)
public class NoOpExecutionGateway implements ExecutionGateway {

    private static final Logger log = LoggerFactory.getLogger(NoOpExecutionGateway.class);

    @Override
    public ExecutionResponse execute(ExecutionCommand command) {
        log.warn("Execution gateway not configured for requestId={} actionType={}",
                command.requestId(), command.actionType());
        return ExecutionResponse.failure("Execution gateway is not configured");
    }
}

