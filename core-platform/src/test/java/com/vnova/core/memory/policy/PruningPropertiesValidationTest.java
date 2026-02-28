package com.vnova.core.memory.policy;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates {@link PruningProperties} defaults, custom binding,
 * constraint enforcement, and fail-fast behavior.
 */
class PruningPropertiesValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    // ---- defaults ----

    @Test
    void shouldHaveCorrectDefaults() {
        PruningProperties props = new PruningProperties();

        assertTrue(props.isEnabled(), "enabled should default to true");
        assertEquals(4000, props.getMaxTokens(), "max-tokens should default to 4000");
        assertEquals(80, props.getTriggerPercentage(), "trigger-percentage should default to 80");

        Set<ConstraintViolation<PruningProperties>> violations = validator.validate(props);
        assertTrue(violations.isEmpty(), "Defaults must pass validation");
    }

    @Test
    void shouldAcceptCustomValues() {
        PruningProperties props = new PruningProperties();
        props.setEnabled(false);
        props.setMaxTokens(8000);
        props.setTriggerPercentage(90);

        assertFalse(props.isEnabled());
        assertEquals(8000, props.getMaxTokens());
        assertEquals(90, props.getTriggerPercentage());
        assertTrue(validator.validate(props).isEmpty());
    }

    // ---- max-tokens boundaries ----

    @Test
    void shouldAcceptMinMaxTokens() {
        PruningProperties props = valid();
        props.setMaxTokens(1);
        assertTrue(validator.validate(props).isEmpty(),
                "max-tokens = 1 should be valid");
    }

    @Test
    void shouldAcceptModelLimitMaxTokens() {
        PruningProperties props = valid();
        props.setMaxTokens(PruningProperties.MODEL_TOKEN_LIMIT);
        assertTrue(validator.validate(props).isEmpty(),
                "max-tokens = MODEL_TOKEN_LIMIT should be valid");
    }

    @Test
    void shouldRejectZeroMaxTokens() {
        PruningProperties props = valid();
        props.setMaxTokens(0);
        assertFalse(validator.validate(props).isEmpty(),
                "max-tokens = 0 must be rejected");
    }

    @Test
    void shouldRejectNegativeMaxTokens() {
        PruningProperties props = valid();
        props.setMaxTokens(-1);
        assertFalse(validator.validate(props).isEmpty(),
                "max-tokens = -1 must be rejected");
    }

    @Test
    void shouldRejectMaxTokensExceedingModelLimit() {
        PruningProperties props = valid();
        props.setMaxTokens(PruningProperties.MODEL_TOKEN_LIMIT + 1);
        Set<ConstraintViolation<PruningProperties>> violations = validator.validate(props);
        assertFalse(violations.isEmpty(),
                "max-tokens exceeding MODEL_TOKEN_LIMIT must be rejected");
    }

    // ---- trigger-percentage boundaries ----

    @ParameterizedTest
    @ValueSource(ints = { 50, 70, 80, 95 })
    void shouldAcceptValidTriggerPercentages(int pct) {
        PruningProperties props = valid();
        props.setTriggerPercentage(pct);
        assertTrue(validator.validate(props).isEmpty(),
                "trigger-percentage = " + pct + " should be valid");
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 1, 49 })
    void shouldRejectTriggerPercentageBelowMinimum(int pct) {
        PruningProperties props = valid();
        props.setTriggerPercentage(pct);
        assertFalse(validator.validate(props).isEmpty(),
                "trigger-percentage = " + pct + " must be rejected (below 50)");
    }

    @ParameterizedTest
    @ValueSource(ints = { 96, 100, 200 })
    void shouldRejectTriggerPercentageAboveMaximum(int pct) {
        PruningProperties props = valid();
        props.setTriggerPercentage(pct);
        assertFalse(validator.validate(props).isEmpty(),
                "trigger-percentage = " + pct + " must be rejected (above 95)");
    }

    // ---- integration with ContextSizePolicy ----

    @Test
    void shouldIntegrateWithContextSizePolicy() {
        PruningProperties props = new PruningProperties();
        props.setMaxTokens(100);
        props.setTriggerPercentage(80);

        ContextSizePolicy policy = new ContextSizePolicy(props);

        assertEquals(100, policy.getMaxTokensPerSession());
        assertEquals(80, policy.getSafeMarginTokenThreshold());
        assertTrue(policy.needsPruning(80));
        assertFalse(policy.needsPruning(79));
        assertEquals(1, policy.calculateTokensToPruneToSafeMargin(80));
    }

    // ---- startup logger (unit-level) ----

    @Test
    void shouldExposeConstantsForDocumentation() {
        assertEquals(128_000, PruningProperties.MODEL_TOKEN_LIMIT);
        assertEquals(50, PruningProperties.MIN_TRIGGER_PCT);
        assertEquals(95, PruningProperties.MAX_TRIGGER_PCT);
    }

    // ---- helper ----

    /** Returns a PruningProperties with valid defaults for single-field testing. */
    private PruningProperties valid() {
        return new PruningProperties(); // defaults pass validation
    }
}
