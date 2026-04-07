package com.vnova.core.turn.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/**
 * Metadata for audio chunk sequencing.
 * Allows clients to submit timestamped, ordered audio segments
 * enabling the platform to preserve chronological ordering.
 */
public record AudioChunkMeta(

    @JsonProperty("chunk_index")
    int chunkIndex,

    @JsonProperty("chunk_timestamp")
    Instant chunkTimestamp,

    @JsonProperty("total_chunks")
    Integer totalChunks,

    @JsonProperty("format")
    String format
) {}
