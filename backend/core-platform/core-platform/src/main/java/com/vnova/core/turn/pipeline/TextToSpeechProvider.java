package com.vnova.core.turn.pipeline;

import reactor.core.publisher.Mono;

/**
 * Generic contract for external Text-to-Speech (TTS) providers (e.g. Google TTS, Amazon Polly, ElevenLabs).
 */
public interface TextToSpeechProvider {

    /**
     * Gets the name of this TTS provider (for logging and error reporting).
     * @return provider name (e.g., "STUB", "GOOGLE_CLOUD", "POLLY")
     */
    default String getProviderName() {
        return "UNKNOWN";
    }

    /**
     * Synthesizes text into audio data representing generated speech.
     *
     * @param text the exact transcript string to be rendered
     * @return Mono wrapping the absolute local file path where the generated audio is stored
     */
    Mono<String> synthesize(String text);
}
