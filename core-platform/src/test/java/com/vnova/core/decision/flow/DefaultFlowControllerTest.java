package com.vnova.core.decision.flow;

import com.vnova.contracts.action.ActionType;
import com.vnova.core.decision.model.FlowStatus;
import com.vnova.core.decision.model.NormalizedIntent;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultFlowControllerTest {

    private final DefaultFlowController flowController = new DefaultFlowController();

    @Test
    void generalAction_isAllowedButNotRoutedToExecution() {
        NormalizedIntent intent = new NormalizedIntent(
                "tenant-1", "session-1", "request-1",
                ActionType.GENERAL,
                Map.of(),
                Map.of()
        );

        FlowControlDecision decision = flowController.evaluate(intent);

        assertThat(decision.status()).isEqualTo(FlowStatus.ALLOWED);
        assertThat(decision.allowExecution()).isFalse();
        assertThat(decision.ruleCode()).isEqualTo("GENERAL_NO_EXECUTION");
    }

    @Test
    void flowBlockedMetadata_preventsExecutionRouting() {
        NormalizedIntent intent = new NormalizedIntent(
                "tenant-1", "session-1", "request-1",
                ActionType.CHECKOUT,
                Map.of("cartId", "cart-1"),
                Map.of("flowBlocked", true)
        );

        FlowControlDecision decision = flowController.evaluate(intent);

        assertThat(decision.status()).isEqualTo(FlowStatus.BLOCKED);
        assertThat(decision.allowExecution()).isFalse();
        assertThat(decision.ruleCode()).isEqualTo("FLOW_BLOCKED_BY_METADATA");
    }
}

