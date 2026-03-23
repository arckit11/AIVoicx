package com.vnova.core.decision.validation;

import com.vnova.contracts.action.ActionType;
import com.vnova.core.decision.model.NormalizedIntent;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DefaultActionValidatorTest {

    private final DefaultActionValidator validator = new DefaultActionValidator();

    @Test
    void validatesSearchProductPayload() {
        NormalizedIntent valid = new NormalizedIntent(
                "tenant-1", "session-1", "request-1",
                ActionType.SEARCH_PRODUCT,
                Map.of("query", "laptop"),
                Map.of()
        );

        ActionValidationResult result = validator.validate(valid);

        assertThat(result.passed()).isTrue();
        assertThat(result.errorCode()).isNull();
    }

    @Test
    void rejectsMissingRequiredPayloadAndSensitiveKeys() {
        NormalizedIntent missingField = new NormalizedIntent(
                "tenant-1", "session-1", "request-1",
                ActionType.ADD_TO_CART,
                Map.of("quantity", 1),
                Map.of()
        );

        ActionValidationResult missingFieldResult = validator.validate(missingField);
        assertThat(missingFieldResult.passed()).isFalse();
        assertThat(missingFieldResult.errorCode()).isEqualTo("PRODUCT_ID_MISSING");

        NormalizedIntent sensitivePayload = new NormalizedIntent(
                "tenant-1", "session-1", "request-1",
                ActionType.SEARCH_PRODUCT,
                Map.of("query", "phone", "authorizationToken", "abc"),
                Map.of()
        );

        ActionValidationResult sensitiveResult = validator.validate(sensitivePayload);
        assertThat(sensitiveResult.passed()).isFalse();
        assertThat(sensitiveResult.errorCode()).isEqualTo("PAYLOAD_FORBIDDEN_KEY");

        Map<String, Object> payloadWithNullKey = new LinkedHashMap<>();
        payloadWithNullKey.put(null, "bad");
        payloadWithNullKey.put("query", "phone");

        NormalizedIntent invalidKeyPayload = new NormalizedIntent(
                "tenant-1", "session-1", "request-1",
                ActionType.SEARCH_PRODUCT,
                payloadWithNullKey,
                Map.of()
        );

        ActionValidationResult invalidKeyResult = validator.validate(invalidKeyPayload);
        assertThat(invalidKeyResult.passed()).isFalse();
        assertThat(invalidKeyResult.errorCode()).isEqualTo("PAYLOAD_INVALID_KEY");
    }
}
