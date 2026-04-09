package com.vnova.core.turn.pipeline.stages;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.VoicePipelineStage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class SpeechToTextStage implements VoicePipelineStage {

    private final com.vnova.core.turn.pipeline.SpeechToTextProvider sttProvider;

    public SpeechToTextStage(com.vnova.core.turn.pipeline.providers.ElevenLabsSttProvider sttProvider) {
        this.sttProvider = sttProvider;
    }

    @Override
    public String getStageName() {
        return "SPEECH_TO_TEXT";
    }

    @Override
    public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
        return sttProvider.transcribe(request.getAudioFilePath())
                .map(result -> {
                    if (request.getMetadata() == null) {
                        request.setMetadata(new java.util.HashMap<>());
                    }
                    request.getMetadata().put("transcript", result.transcriptText());
                    return request;
                })
                .onErrorResume(e -> {
                    // Even if STT fails, we propagate to ensure Turn logging can capture failure
                    if (request.getMetadata() == null) {
                        request.setMetadata(new java.util.HashMap<>());
                    }
                    request.getMetadata().put("stt_error", e.getMessage());
                    return Mono.just(request);
                });
    }
}
