package com.vnova.core.turn.pipeline.stages;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.VoicePipelineStage;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.io.File;

@Component
public class AudioValidationStage implements VoicePipelineStage {

    @Override
    public String getStageName() {
        return "AUDIO_VALIDATION";
    }

    @Override
    public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
        File audioFile = new File(request.getAudioFilePath());
        if (!audioFile.exists() || audioFile.length() == 0) {
            return Mono.error(new IllegalStateException("Audio validation failed: file missing or empty before execution"));
        }
        return Mono.just(request);
    }
}
