package com.vnova.core.decision;

import com.vnova.contracts.execution.ExecutionResponse;
import com.vnova.core.decision.execution.ExecutionCommand;
import com.vnova.core.decision.execution.ExecutionGateway;
import com.vnova.core.decision.flow.FlowControlDecision;
import com.vnova.core.decision.flow.FlowController;
import com.vnova.core.decision.model.DecisionResult;
import com.vnova.core.decision.model.DecisionStatus;
import com.vnova.core.decision.model.ExecutionStatus;
import com.vnova.core.decision.model.FlowStatus;
import com.vnova.core.decision.model.NormalizedIntent;
import com.vnova.core.decision.model.ValidationStatus;
import com.vnova.core.decision.validation.ActionValidationResult;
import com.vnova.core.decision.validation.ActionValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Central deterministic orchestration entry point for decision handling.
 */
@Service
public class DecisionService {

    private static final Logger log = LoggerFactory.getLogger(DecisionService.class);

    private final ActionValidator actionValidator;
    private final FlowController flowController;
    private final ExecutionGateway executionGateway;

    public DecisionService(
            ActionValidator actionValidator,
            FlowController flowController,
            ExecutionGateway executionGateway
    ) {
        this.actionValidator = actionValidator;
        this.flowController = flowController;
        this.executionGateway = executionGateway;
    }

    /**
     * Strict deterministic flow:
     * NormalizedIntent -> DecisionService -> Validator -> FlowController -> Executor.
     */
    public DecisionResult processDecision(NormalizedIntent normalizedIntent) {
        Instant now = Instant.now();

        // Step 3: Accept NormalizedIntent
        if (normalizedIntent == null) {
            return new DecisionResult(
                    null,
                    null,
                    null,
                    null,
                    ValidationStatus.FAILED,
                    FlowStatus.NOT_RUN,
                    ExecutionStatus.NOT_RUN,
                    DecisionStatus.REJECTED,
                    false,
                    "INTENT_MISSING",
                    "NormalizedIntent must not be null",
                    null,
                    now
            );
        }

        log.info("Decision processing started requestId={} tenantId={} sessionId={} actionType={}",
                normalizedIntent.requestId(), normalizedIntent.tenantId(), normalizedIntent.sessionId(),
                normalizedIntent.actionType());

        // Step 4: Call Action Validator
        ActionValidationResult validationResult = actionValidator.validate(normalizedIntent);
        if (!validationResult.passed()) {
            return new DecisionResult(
                    normalizedIntent.requestId(),
                    normalizedIntent.tenantId(),
                    normalizedIntent.sessionId(),
                    normalizedIntent.actionType(),
                    ValidationStatus.FAILED,
                    FlowStatus.NOT_RUN,
                    ExecutionStatus.NOT_RUN,
                    DecisionStatus.REJECTED,
                    false,
                    validationResult.errorCode(),
                    validationResult.errorMessage(),
                    null,
                    now
            );
        }

        // Step 5: Call Flow Controller
        FlowControlDecision flowDecision = flowController.evaluate(normalizedIntent);
        if (flowDecision.status() == FlowStatus.BLOCKED) {
            return new DecisionResult(
                    normalizedIntent.requestId(),
                    normalizedIntent.tenantId(),
                    normalizedIntent.sessionId(),
                    normalizedIntent.actionType(),
                    ValidationStatus.PASSED,
                    FlowStatus.BLOCKED,
                    ExecutionStatus.NOT_RUN,
                    DecisionStatus.FLOW_BLOCKED,
                    false,
                    flowDecision.ruleCode(),
                    flowDecision.message(),
                    null,
                    now
            );
        }
        if (!flowDecision.allowExecution()) {
            return new DecisionResult(
                    normalizedIntent.requestId(),
                    normalizedIntent.tenantId(),
                    normalizedIntent.sessionId(),
                    normalizedIntent.actionType(),
                    ValidationStatus.PASSED,
                    FlowStatus.ALLOWED,
                    ExecutionStatus.SKIPPED,
                    DecisionStatus.NO_ACTION,
                    false,
                    flowDecision.ruleCode(),
                    flowDecision.message(),
                    null,
                    now
            );
        }

        // Step 6: Route to execution layer
        ExecutionCommand executionCommand = new ExecutionCommand(
                normalizedIntent.tenantId(),
                normalizedIntent.sessionId(),
                normalizedIntent.requestId(),
                normalizedIntent.actionType(),
                normalizedIntent.actionPayload(),
                normalizedIntent.metadata()
        );

        try {
            ExecutionResponse executionResponse = executionGateway.execute(executionCommand);

            // Step 7: Return structured decision result
            if (executionResponse.success()) {
                return new DecisionResult(
                        normalizedIntent.requestId(),
                        normalizedIntent.tenantId(),
                        normalizedIntent.sessionId(),
                        normalizedIntent.actionType(),
                        ValidationStatus.PASSED,
                        FlowStatus.ALLOWED,
                        ExecutionStatus.SUCCESS,
                        DecisionStatus.EXECUTED,
                        true,
                        null,
                        null,
                        executionResponse,
                        now
                );
            }

            return new DecisionResult(
                    normalizedIntent.requestId(),
                    normalizedIntent.tenantId(),
                    normalizedIntent.sessionId(),
                    normalizedIntent.actionType(),
                    ValidationStatus.PASSED,
                    FlowStatus.ALLOWED,
                    ExecutionStatus.FAILED,
                    DecisionStatus.EXECUTION_FAILED,
                    true,
                    "EXECUTION_FAILED",
                    executionResponse.message(),
                    executionResponse,
                    now
            );
        } catch (RuntimeException ex) {
            log.error("Decision execution failed requestId={} actionType={} reason={}",
                    normalizedIntent.requestId(), normalizedIntent.actionType(), ex.getClass().getSimpleName());
            return new DecisionResult(
                    normalizedIntent.requestId(),
                    normalizedIntent.tenantId(),
                    normalizedIntent.sessionId(),
                    normalizedIntent.actionType(),
                    ValidationStatus.PASSED,
                    FlowStatus.ALLOWED,
                    ExecutionStatus.FAILED,
                    DecisionStatus.EXECUTION_FAILED,
                    true,
                    "EXECUTION_ERROR",
                    "Execution layer routing failed",
                    null,
                    now
            );
        }
    }
}
