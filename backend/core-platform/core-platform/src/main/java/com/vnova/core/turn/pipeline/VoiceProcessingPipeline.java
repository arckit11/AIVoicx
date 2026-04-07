package com.vnova.core.turn.pipeline;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Executes a deterministic sequence of functional stages on a Voice processing request.
 */
public class VoiceProcessingPipeline {

    private static final Logger log = LoggerFactory.getLogger(VoiceProcessingPipeline.class);
    
    private final List<VoicePipelineStage> stages;

    public VoiceProcessingPipeline(List<VoicePipelineStage> stages) {
        this.stages = stages;
    }

    public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
        Mono<VoiceProcessingRequest> sequence = Mono.just(request);
        
        for (VoicePipelineStage stage : stages) {
            sequence = sequence
                    .doOnNext(req -> log.info("Voice pipeline stage: {}", stage.getStageName()))
                    .flatMap(stage::execute);
        }
        
        return sequence;
    }
}
