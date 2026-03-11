package com.vnova.core.decision;

import com.vnova.core.decision.execution.ExecutionGateway;
import com.vnova.core.decision.execution.NoOpExecutionGateway;
import com.vnova.core.decision.flow.DefaultFlowController;
import com.vnova.core.decision.flow.FlowController;
import com.vnova.core.decision.validation.ActionValidator;
import com.vnova.core.decision.validation.DefaultActionValidator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;

@SpringJUnitConfig(classes = DecisionServiceWiringTest.Config.class)
class DecisionServiceWiringTest {

    @Configuration
    @Import({
            DecisionService.class,
            DefaultActionValidator.class,
            DefaultFlowController.class,
            NoOpExecutionGateway.class
    })
    static class Config {
    }

    @Autowired
    private DecisionService decisionService;

    @Autowired
    private ActionValidator actionValidator;

    @Autowired
    private FlowController flowController;

    @Autowired
    private ExecutionGateway executionGateway;

    @Test
    void decisionService_isWiredWithDefaultCollaborators() {
        assertThat(decisionService).isNotNull();
        assertThat(actionValidator).isNotNull();
        assertThat(flowController).isNotNull();
        assertThat(executionGateway).isInstanceOf(NoOpExecutionGateway.class);
    }
}

