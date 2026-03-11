package com.vnova.core.decision.model;

import com.vnova.contracts.action.ActionType;
import com.vnova.core.decision.execution.ExecutionCommand;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DecisionInputModelTest {

    @Test
    void normalizedIntent_defensivelyCopiesMapsAndPreservesNullValues() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("query", null);

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("endpoint", null);

        NormalizedIntent intent = new NormalizedIntent(
                "tenant-1",
                "session-1",
                "request-1",
                ActionType.SEARCH_PRODUCT,
                payload,
                metadata
        );

        payload.put("mutated", true);
        metadata.put("mutated", true);

        assertThat(intent.actionPayload()).containsEntry("query", null);
        assertThat(intent.metadata()).containsEntry("endpoint", null);
        assertThat(intent.actionPayload()).doesNotContainKey("mutated");
        assertThat(intent.metadata()).doesNotContainKey("mutated");
        assertThatThrownBy(() -> intent.actionPayload().put("newKey", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void executionCommand_defensivelyCopiesMapsAndPreservesNullValues() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("productId", "sku-1");
        payload.put("note", null);

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("endpoint", "/api/checkout");
        metadata.put("correlationId", null);

        ExecutionCommand command = new ExecutionCommand(
                "tenant-1",
                "session-1",
                "request-1",
                ActionType.ADD_TO_CART,
                payload,
                metadata
        );

        payload.put("mutated", true);
        metadata.put("mutated", true);

        assertThat(command.actionPayload()).containsEntry("note", null);
        assertThat(command.metadata()).containsEntry("correlationId", null);
        assertThat(command.actionPayload()).doesNotContainKey("mutated");
        assertThat(command.metadata()).doesNotContainKey("mutated");
        assertThatThrownBy(() -> command.metadata().put("newKey", "value"))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
