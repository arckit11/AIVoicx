package com.vnova.core.turn.pipeline;

import reactor.core.publisher.Mono;

/**
 * Generic contract for external Speech-to-Text providers (Whisper, Google Speech, etc.).
 */
public interface SpeechToTextProvider {

    /**
     * Transcribes physical audio files into text.
     *
     * @param audioFilePath the path to the stored audio file
     * @return Mono wrapping the transcription result
     */
    Mono<String> transcribe(String audioFilePath);
}
