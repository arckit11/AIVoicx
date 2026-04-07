package com.vnova.core.memory.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for explicitly injecting a conversation turn into memory.
 * This bypasses the orchestration pipeline and AI models, allowing direct
 * state mutation (e.g. for persisting system prompts, summaries, or context).
 */
public record AppendTurnRequest(

    /**
     * The role of the participant appending the turn.
     * Common values: "system", "user", "assistant".
     */
    @NotBlank(message = "Role must not be blank")
    String role,

    /**
     * The classification of the turn.
     * Examples: "message", "summary", "context".
     */
    @NotBlank(message = "Turn type must not be blank")
    String turnType,

    /**
     * The textual content of the memory update.
     */
    @NotBlank(message = "Content must not be blank")
    String content,

    /**
     * Optional stringified JSON metadata to attach to the turn.
     */
    String metadata
) {}
