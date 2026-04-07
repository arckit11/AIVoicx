package com.vnova.core.turn.pipeline.stages;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.VoicePipelineStage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class SpeechToTextStage implements VoicePipelineStage {

    @Override
    public String getStageName() {
        return "SPEECH_TO_TEXT";
    }

    @Override
    public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
        // Placeholder for future implementation integrating STT Providers
        return Mono.just(request);
    }
}
