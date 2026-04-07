package com.vnova.core.memory.policy;

import org.springframework.stereotype.Component;

/**
 * A fast, heuristic-based token estimator.
 * Uses a general rule of thumb that 1 character approximates 0.25 tokens
 * for standard English text. This acts as a lightweight approach avoiding heavy
 * JNI integrations or deep tokenizer dependencies until exact accuracy is
 * required.
 */
@Component
public class HeuristicTokenEstimator implements TokenEstimator {

    private static final double CHAR_TO_TOKEN_RATIO = 0.25;

    @Override
    public int estimate(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }

        // Simple heuristic calculation: 1 character ~= 0.25 tokens
        return (int) Math.ceil(text.length() * CHAR_TO_TOKEN_RATIO);
    }
}
