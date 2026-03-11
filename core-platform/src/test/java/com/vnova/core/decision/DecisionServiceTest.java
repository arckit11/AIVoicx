package com.vnova.core.decision;

import com.vnova.contracts.action.ActionType;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DecisionServiceTest {

    @Mock
    private ActionValidator actionValidator;

    @Mock
    private FlowController flowController;

    @Mock
    private ExecutionGateway executionGateway;

    @Test
    void processDecision_followsStrictOrderAndReturnsStructuredSuccess() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);
        NormalizedIntent intent = sampleIntent();

        when(actionValidator.validate(intent)).thenReturn(ActionValidationResult.pass());
        when(flowController.evaluate(intent)).thenReturn(FlowControlDecision.allow("DEFAULT_ALLOW"));
        when(executionGateway.execute(new ExecutionCommand(
                intent.tenantId(), intent.sessionId(), intent.requestId(), intent.actionType(),
                intent.actionPayload(), intent.metadata())))
                .thenReturn(ExecutionResponse.success("ok", Map.of("executionId", "exec-1")));

        DecisionResult result = service.processDecision(intent);

        InOrder inOrder = inOrder(actionValidator, flowController, executionGateway);
        inOrder.verify(actionValidator).validate(intent);
        inOrder.verify(flowController).evaluate(intent);
        inOrder.verify(executionGateway).execute(new ExecutionCommand(
                intent.tenantId(), intent.sessionId(), intent.requestId(), intent.actionType(),
                intent.actionPayload(), intent.metadata()));
        inOrder.verifyNoMoreInteractions();

        assertThat(result.validationStatus()).isEqualTo(ValidationStatus.PASSED);
        assertThat(result.flowStatus()).isEqualTo(FlowStatus.ALLOWED);
        assertThat(result.executionStatus()).isEqualTo(ExecutionStatus.SUCCESS);
        assertThat(result.decisionStatus()).isEqualTo(DecisionStatus.EXECUTED);
        assertThat(result.routedToExecution()).isTrue();
        assertThat(result.executionResponse()).isNotNull();
        assertThat(result.executionResponse().success()).isTrue();
    }

    @Test
    void validatorFailure_stopsBeforeFlowControllerAndExecutor() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);
        NormalizedIntent intent = sampleIntent();

        when(actionValidator.validate(intent))
                .thenReturn(ActionValidationResult.fail("ACTION_MISSING", "actionType is required"));

        DecisionResult result = service.processDecision(intent);

        verify(actionValidator).validate(intent);
        verify(flowController, never()).evaluate(intent);
        verify(executionGateway, never()).execute(org.mockito.ArgumentMatchers.any());

        assertThat(result.validationStatus()).isEqualTo(ValidationStatus.FAILED);
        assertThat(result.flowStatus()).isEqualTo(FlowStatus.NOT_RUN);
        assertThat(result.executionStatus()).isEqualTo(ExecutionStatus.NOT_RUN);
        assertThat(result.decisionStatus()).isEqualTo(DecisionStatus.REJECTED);
        assertThat(result.routedToExecution()).isFalse();
    }

    @Test
    void flowControllerRejection_stopsBeforeExecutor() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);
        NormalizedIntent intent = sampleIntent();

        when(actionValidator.validate(intent)).thenReturn(ActionValidationResult.pass());
        when(flowController.evaluate(intent)).thenReturn(
                FlowControlDecision.block("FLOW_BLOCKED_BY_POLICY", "Blocked by deterministic rule"));

        DecisionResult result = service.processDecision(intent);

        verify(actionValidator).validate(intent);
        verify(flowController).evaluate(intent);
        verify(executionGateway, never()).execute(org.mockito.ArgumentMatchers.any());

        assertThat(result.validationStatus()).isEqualTo(ValidationStatus.PASSED);
        assertThat(result.flowStatus()).isEqualTo(FlowStatus.BLOCKED);
        assertThat(result.executionStatus()).isEqualTo(ExecutionStatus.NOT_RUN);
        assertThat(result.decisionStatus()).isEqualTo(DecisionStatus.FLOW_BLOCKED);
        assertThat(result.routedToExecution()).isFalse();
    }

    @Test
    void flowControllerAllowsButSkipsExecution_returnsNoActionWithoutCallingExecutor() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);
        NormalizedIntent intent = new NormalizedIntent(
                "tenant-1",
                "session-1",
                "request-1",
                ActionType.GENERAL,
                Map.of(),
                Map.of("endpoint", "/api/conversation")
        );

        when(actionValidator.validate(intent)).thenReturn(ActionValidationResult.pass());
        when(flowController.evaluate(intent)).thenReturn(
                FlowControlDecision.noExecution("GENERAL_NO_EXECUTION", "No execution required"));

        DecisionResult result = service.processDecision(intent);

        InOrder inOrder = inOrder(actionValidator, flowController, executionGateway);
        inOrder.verify(actionValidator).validate(intent);
        inOrder.verify(flowController).evaluate(intent);
        verify(executionGateway, never()).execute(org.mockito.ArgumentMatchers.any());
        verifyNoMoreInteractions(executionGateway);

        assertThat(result.validationStatus()).isEqualTo(ValidationStatus.PASSED);
        assertThat(result.flowStatus()).isEqualTo(FlowStatus.ALLOWED);
        assertThat(result.executionStatus()).isEqualTo(ExecutionStatus.SKIPPED);
        assertThat(result.decisionStatus()).isEqualTo(DecisionStatus.NO_ACTION);
        assertThat(result.routedToExecution()).isFalse();
    }

    @Test
    void successfulFlow_preservesTenantSessionAndRequestContextInExecutionCommand() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);
        NormalizedIntent intent = sampleIntent();

        when(actionValidator.validate(intent)).thenReturn(ActionValidationResult.pass());
        when(flowController.evaluate(intent)).thenReturn(FlowControlDecision.allow("DEFAULT_ALLOW"));
        when(executionGateway.execute(org.mockito.ArgumentMatchers.any()))
                .thenReturn(ExecutionResponse.success("executed", Map.of("status", "ok")));

        service.processDecision(intent);

        ArgumentCaptor<ExecutionCommand> captor = ArgumentCaptor.forClass(ExecutionCommand.class);
        verify(executionGateway).execute(captor.capture());

        ExecutionCommand command = captor.getValue();
        assertThat(command.tenantId()).isEqualTo(intent.tenantId());
        assertThat(command.sessionId()).isEqualTo(intent.sessionId());
        assertThat(command.requestId()).isEqualTo(intent.requestId());
        assertThat(command.actionType()).isEqualTo(intent.actionType());
        assertThat(command.actionPayload()).isEqualTo(intent.actionPayload());
    }

    @Test
    void sameInput_producesSameDecisionOutcomeWithSameDependencies() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);
        NormalizedIntent intent = sampleIntent();

        when(actionValidator.validate(intent)).thenReturn(ActionValidationResult.pass());
        when(flowController.evaluate(intent)).thenReturn(FlowControlDecision.allow("DEFAULT_ALLOW"));
        when(executionGateway.execute(org.mockito.ArgumentMatchers.any()))
                .thenReturn(ExecutionResponse.success("ok", Map.of("executionId", "deterministic")));

        DecisionResult first = service.processDecision(intent);
        DecisionResult second = service.processDecision(intent);

        assertThat(first.requestId()).isEqualTo(second.requestId());
        assertThat(first.tenantId()).isEqualTo(second.tenantId());
        assertThat(first.sessionId()).isEqualTo(second.sessionId());
        assertThat(first.actionType()).isEqualTo(second.actionType());
        assertThat(first.validationStatus()).isEqualTo(second.validationStatus());
        assertThat(first.flowStatus()).isEqualTo(second.flowStatus());
        assertThat(first.executionStatus()).isEqualTo(second.executionStatus());
        assertThat(first.decisionStatus()).isEqualTo(second.decisionStatus());
        assertThat(first.errorCode()).isEqualTo(second.errorCode());
        assertThat(first.errorMessage()).isEqualTo(second.errorMessage());
        assertThat(first.executionResponse()).isEqualTo(second.executionResponse());
    }

    @Test
    void executionError_returnsStructuredFailureResult() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);
        NormalizedIntent intent = sampleIntent();

        when(actionValidator.validate(intent)).thenReturn(ActionValidationResult.pass());
        when(flowController.evaluate(intent)).thenReturn(FlowControlDecision.allow("DEFAULT_ALLOW"));
        when(executionGateway.execute(org.mockito.ArgumentMatchers.any()))
                .thenThrow(new IllegalStateException("downstream unavailable"));

        DecisionResult result = service.processDecision(intent);

        assertThat(result.validationStatus()).isEqualTo(ValidationStatus.PASSED);
        assertThat(result.flowStatus()).isEqualTo(FlowStatus.ALLOWED);
        assertThat(result.executionStatus()).isEqualTo(ExecutionStatus.FAILED);
        assertThat(result.decisionStatus()).isEqualTo(DecisionStatus.EXECUTION_FAILED);
        assertThat(result.errorCode()).isEqualTo("EXECUTION_ERROR");
        assertThat(result.errorMessage()).isEqualTo("Execution layer routing failed");
    }

    @Test
    void nullIntent_returnsStructuredRejection() {
        DecisionService service = new DecisionService(actionValidator, flowController, executionGateway);

        DecisionResult result = service.processDecision(null);

        verify(actionValidator, never()).validate(org.mockito.ArgumentMatchers.any());
        verify(flowController, never()).evaluate(org.mockito.ArgumentMatchers.any());
        verify(executionGateway, never()).execute(org.mockito.ArgumentMatchers.any());
        assertThat(result.decisionStatus()).isEqualTo(DecisionStatus.REJECTED);
        assertThat(result.validationStatus()).isEqualTo(ValidationStatus.FAILED);
        assertThat(result.errorCode()).isEqualTo("INTENT_MISSING");
    }

    private NormalizedIntent sampleIntent() {
        return new NormalizedIntent(
                "tenant-1",
                "session-1",
                "request-1",
                ActionType.SEARCH_PRODUCT,
                Map.of("query", "coffee maker"),
                Map.of("endpoint", "/api/conversation")
        );
    }
}
