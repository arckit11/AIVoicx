package com.vnova.core.decision.validation;

import com.vnova.core.decision.model.NormalizedIntent;

/**
 * Validates normalized action intent before flow-control and execution routing.
 */
@FunctionalInterface
public interface ActionValidator {

    ActionValidationResult validate(NormalizedIntent normalizedIntent);
}

