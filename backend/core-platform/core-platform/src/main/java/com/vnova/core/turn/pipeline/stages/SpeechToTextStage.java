package com.vnova.core.turn.pipeline.stages;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.vnova.core.turn.dto.TranscriptResult;
import com.vnova.core.turn.exception.SttProviderException;
import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.SpeechToTextProvider;
import com.vnova.core.turn.pipeline.VoicePipelineStage;

import reactor.core.publisher.Mono;

@Component
public class SpeechToTextStage implements VoicePipelineStage {

    private static final Logger log = LoggerFactory.getLogger(SpeechToTextStage.class);

    private final SpeechToTextProvider sttProvider;

    public SpeechToTextStage(SpeechToTextProvider sttProvider) {
        this.sttProvider = sttProvider;
    }

    @Override
    public String getStageName() {
        return "SPEECH_TO_TEXT";
    }

    @Override
    public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
        long startNs = System.nanoTime();

        return sttProvider.transcribe(request.getAudioFilePath())
                .doOnNext(transcript -> {
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                    request.setTranscript(transcript);
                    log.info("Speech-to-text transcription completed | session={} | turn={} | provider={} | text_length={} | confidence={} | latency={}ms",
                            request.getSessionId(),
                            request.getTurnId(),
                            transcript.providerName(),
                            transcript.transcriptText().length(),
                            String.format("%.2f", transcript.confidence()),
                            elapsedMs);
                })
                .map(transcript -> request)
                .onErrorResume(throwable -> {
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000;
                    if (throwable instanceof SttProviderException sttEx) {
                        log.warn("Speech-to-text provider error | session={} | turn={} | provider_name={} | http_status={} | latency={}ms | error={}",
                                request.getSessionId(),
                                request.getTurnId(),
                                sttEx.getProviderName(),
                                sttEx.getHttpStatus(),
                                elapsedMs,
                                sttEx.getMessage());
                    } else {
                        log.warn("Speech-to-text transcription error | session={} | turn={} | latency={}ms | error={}",
                                request.getSessionId(),
                                request.getTurnId(),
                                elapsedMs,
                                throwable != null ? throwable.getMessage() : "unknown error");
                    }
                    // Return empty transcript on failure (graceful degradation)
                    request.setTranscript(new TranscriptResult("", 0.0, "unknown", 0L, "error"));
                    return Mono.just(request);
                });
    }
}
