package com.vnova.core.turn.orchestrator.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.vnova.core.turn.dto.TranscriptResult;

/**
 * Context payload traveling through the Voice Orchestration Pipeline.
 */
public class VoiceProcessingRequest {

    private UUID turnId;
    private UUID sessionId;
    private UUID correlationId;
    private String audioFilePath;
    private Map<String, Object> metadata;
    private Instant receivedAt;
    private TranscriptResult transcript;
    private String synthesizedAudioPath;

    public VoiceProcessingRequest(UUID turnId, UUID sessionId, UUID correlationId, String audioFilePath, Map<String, Object> metadata, Instant receivedAt) {
        this.turnId = turnId;
        this.sessionId = sessionId;
        this.correlationId = correlationId;
        this.audioFilePath = audioFilePath;
        this.metadata = metadata;
        this.receivedAt = receivedAt;
    }

    public UUID getTurnId() {
        return turnId;
    }

    public void setTurnId(UUID turnId) {
        this.turnId = turnId;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public UUID getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(UUID correlationId) {
        this.correlationId = correlationId;
    }

    public String getAudioFilePath() {
        return audioFilePath;
    }

    public void setAudioFilePath(String audioFilePath) {
        this.audioFilePath = audioFilePath;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public TranscriptResult getTranscript() {
        return transcript;
    }

    public void setTranscript(TranscriptResult transcript) {
        this.transcript = transcript;
    }

    public String getSynthesizedAudioPath() {
        return synthesizedAudioPath;
    }

    public void setSynthesizedAudioPath(String synthesizedAudioPath) {
        this.synthesizedAudioPath = synthesizedAudioPath;
    }
}
