package com.vnova.core.decision.intent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.dto.IntentRequest;
import com.vnova.core.decision.intent.exception.IntentPayloadValidationException;

class IntentNormalizerServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final IntentParsingService parsingService = new IntentParsingService(objectMapper);
    private final IntentValidationService validationService = new IntentValidationService(objectMapper, parsingService);
    private final IntentNormalizationService normalizationService = new IntentNormalizationService();
    private final IntentNormalizerService normalizer = new IntentNormalizerService(validationService, normalizationService);

    @Test
    void normalize_validIntent_producesNormalizedIntent() {
        IntentRequest request = new IntentRequest(
                "product.search",
                0.82,
                Map.of("query", "running shoes"));

        NormalizedIntent normalized = normalizer.normalize(request);

        assertThat(normalized.action()).isEqualTo(SupportedIntent.PRODUCT_SEARCH);
        assertThat(normalized.confidence()).isEqualTo(0.82);
        assertThat(normalized.payload()).containsEntry("query", "running shoes");
        assertThat(normalized.interpretedAt()).isNotNull();
    }

    @Test
    void normalize_unknownIntent_isRejected() {
        IntentRequest request = new IntentRequest(
                "made.up.intent",
                0.9,
                Map.of());

        assertThatThrownBy(() -> normalizer.normalize(request))
                .isInstanceOf(IntentPayloadValidationException.class);
    }

    @Test
    void normalize_missingPayload_isAllowedAndBecomesEmptyMap() {
        IntentRequest request = new IntentRequest(
                "checkout",
                0.9,
                null);

        NormalizedIntent normalized = normalizer.normalize(request);

        assertThat(normalized.action()).isEqualTo(SupportedIntent.CHECKOUT);
        assertThat(normalized.payload()).isEmpty();
    }

    @Test
    void normalize_missingConfidence_isRejected() {
        IntentRequest request = new IntentRequest(
                "checkout",
                null,
                Map.of());

        assertThatThrownBy(() -> normalizer.normalize(request))
                .isInstanceOf(IntentPayloadValidationException.class)
                .hasMessageContaining("confidence");
    }

    @Test
    void normalize_outOfRangeConfidence_isRejected() {
        IntentRequest request = new IntentRequest(
                "checkout",
                1.5,
                Map.of());

        assertThatThrownBy(() -> normalizer.normalize(request))
                .isInstanceOf(IntentPayloadValidationException.class);
    }
}

