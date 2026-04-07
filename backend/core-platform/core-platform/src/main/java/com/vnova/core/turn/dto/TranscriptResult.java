package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Canonical, provider-agnostic transcript model.
 * Every STT provider normalizes its vendor-specific response into this record
 * so that downstream pipeline stages and persistence are decoupled from any single vendor.
 */
public record TranscriptResult(

    @JsonProperty("transcript_text")
    String transcriptText,

    @JsonProperty("confidence")
    double confidence,

    @JsonProperty("language_code")
    String languageCode,

    @JsonProperty("duration_ms")
    long durationMs,

    @JsonProperty("provider_name")
    String providerName
) {}
