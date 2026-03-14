package com.vnova.core.decision.intent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.contracts.decision.intent.IntentPayload;
import com.vnova.contracts.decision.intent.SupportedIntent;
import com.vnova.core.decision.intent.exception.IntentPayloadMalformedException;

class IntentParsingServiceTest {

    private final IntentParsingService service = new IntentParsingService(new ObjectMapper());

    @Test
    void parse_nullPayload_isUnsupportedAndSafe() {
        ParsedIntent parsed = service.parse((IntentPayload) null);

        assertThat(parsed.intent()).isEqualTo(SupportedIntent.UNSUPPORTED);
        assertThat(parsed.confidence()).isZero();
        assertThat(parsed.entities()).isEmpty();
        assertThat(parsed.rawIntentName()).isEmpty();
    }

    @Test
    void parse_blankIntent_isUnsupported() {
        ParsedIntent parsed = service.parse(new IntentPayload("   ", 0.9, Map.of("q", "shoes")));

        assertThat(parsed.intent()).isEqualTo(SupportedIntent.UNSUPPORTED);
        assertThat(parsed.rawIntentName()).isEmpty();
        assertThat(parsed.entities()).containsEntry("q", "shoes");
    }

    @Test
    void parse_confidence_isNormalized() {
        assertThat(service.parse(new IntentPayload("product.search", Double.NaN, Map.of())).confidence()).isZero();
        assertThat(service.parse(new IntentPayload("product.search", -1.0, Map.of())).confidence()).isZero();
        assertThat(service.parse(new IntentPayload("product.search", 2.0, Map.of())).confidence()).isEqualTo(1.0);
    }

    @Test
    void parse_intentName_isMappedToSupportedEnum() {
        ParsedIntent parsed = service.parse(new IntentPayload("product.search", 0.7, Map.of()));
        assertThat(parsed.intent()).isEqualTo(SupportedIntent.PRODUCT_SEARCH);
        assertThat(parsed.isSupported()).isTrue();
    }

    @Test
    void parse_entities_areDeeplyImmutable() {
        Map<String, Object> entities = Map.of(
                "product", Map.of("id", "p1", "tags", List.of("new", "sale")),
                "qty", 2
        );

        ParsedIntent parsed = service.parse(new IntentPayload("cart.add", 0.8, entities));

        assertThatThrownBy(() -> parsed.entities().put("x", "y")).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> ((Map<String, Object>) parsed.entities().get("product")).put("x", "y"))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> ((List<?>) ((Map<String, Object>) parsed.entities().get("product")).get("tags")).add("x"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void parseFromJson_malformedJson_throwsControlledException() {
        assertThatThrownBy(() -> service.parseFromJson("{not-json"))
                .isInstanceOf(IntentPayloadMalformedException.class);
    }

    @Test
    void parseFromJson_validJson_isParsed() {
        String json = """
                {
                  "intentName": "order.status",
                  "confidence": 0.66,
                  "entities": { "orderId": "o-123" }
                }
                """;

        ParsedIntent parsed = service.parseFromJson(json);

        assertThat(parsed.intent()).isEqualTo(SupportedIntent.ORDER_STATUS);
        assertThat(parsed.confidence()).isEqualTo(0.66);
        assertThat(parsed.entities()).containsEntry("orderId", "o-123");
    }
}
