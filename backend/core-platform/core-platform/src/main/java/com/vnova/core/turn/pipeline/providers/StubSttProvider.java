package com.vnova.core.turn.pipeline.providers;

import com.vnova.core.turn.dto.TranscriptResult;
import com.vnova.core.turn.pipeline.SpeechToTextProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.io.File;

/**
 * Default stub STT provider for local development and testing.
 * Returns a canned transcript without calling any external service.
 * Active when no real provider is configured (matchIfMissing = true).
 */
@Component
@ConditionalOnProperty(name = "vnova.stt.provider", havingValue = "stub", matchIfMissing = true)
public class StubSttProvider implements SpeechToTextProvider {

    private static final Logger log = LoggerFactory.getLogger(StubSttProvider.class);

    @Override
    public String getProviderName() {
        return "stub";
    }

    @Override
    public Mono<TranscriptResult> transcribe(String audioFilePath) {
        String filename = new File(audioFilePath).getName();

        log.warn("STT stub provider invoked — no real transcription performed | file={}", filename);

        TranscriptResult result = new TranscriptResult(
                "[STT-STUB] Transcription placeholder for: " + filename,
                1.0,
                "en-US",
                0L,
                getProviderName()
        );

        return Mono.just(result);
    }
}
