package com.vnova.core.turn.pipeline;

import com.vnova.core.turn.dto.TranscriptResult;
import reactor.core.publisher.Mono;

/**
 * Generic contract for external Speech-to-Text providers (Whisper, Google Speech, etc.).
 */
public interface SpeechToTextProvider {

    /**
     * Returns the unique name of this STT provider (e.g. "openai-whisper", "google-cloud-stt").
     */
    String getProviderName();

    /**
     * Transcribes physical audio files into a normalized {@link TranscriptResult}.
     *
     * @param audioFilePath the path to the stored audio file
     * @return Mono wrapping the transcription result
     */
    Mono<TranscriptResult> transcribe(String audioFilePath);
}
