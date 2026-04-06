package com.vnova.core.turn.pipeline;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import reactor.core.publisher.Mono;

/**
 * Represents a single logical stage in the voice processing pipeline.
 */
public interface VoicePipelineStage {
    
    /**
     * Executes this pipeline stage.
     *
     * @param request the context flowing through the pipeline
     * @return a Mono emitting the potentially transformed request
     */
    Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request);

    /**
     * @return The descriptive name of the stage used for pipeline lifecycle logging.
     */
    String getStageName();
}
