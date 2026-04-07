package com.vnova.core.memory.policy;

/**
 * Interface for estimating the number of tokens in a given text payload.
 * Abstracted to support transitioning from simple fast heuristics to
 * exactly-matching
 * tokenizers (e.g., JTokkit for OpenAI models) in the future.
 */
public interface TokenEstimator {

    /**
     * Estimates the token count for a text string.
     * 
     * @param text the content to evaluate.
     * @return the estimated number of tokens.
     */
    int estimate(String text);
}
