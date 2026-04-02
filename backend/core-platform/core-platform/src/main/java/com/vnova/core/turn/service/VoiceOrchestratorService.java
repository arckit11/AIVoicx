package com.vnova.core.turn.service;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.VoiceProcessingPipeline;
import com.vnova.core.turn.pipeline.stages.AudioValidationStage;
import com.vnova.core.turn.pipeline.stages.SpeechToTextStage;
import com.vnova.core.turn.pipeline.stages.TurnCreationStage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Dedicated orchestration layer managing multi-stage voice processing flows.
 */
@Service
public class VoiceOrchestratorService {

    private static final Logger log = LoggerFactory.getLogger(VoiceOrchestratorService.class);
    private final VoiceProcessingPipeline pipeline;

    public VoiceOrchestratorService(
            AudioValidationStage audioValidationStage,
            SpeechToTextStage speechToTextStage,
            TurnCreationStage turnCreationStage
    ) {
        // Enforce deterministic stage ordering explicitly rather than relying on unordered Spring autowiring
        this.pipeline = new VoiceProcessingPipeline(List.of(
                audioValidationStage,
                speechToTextStage,
                turnCreationStage
        ));
    }

    /**
     * Entrypoint for initiating the Voice processing sequence spanning STT translation and Turn creation.
     */
    public Mono<VoiceProcessingRequest> processVoiceInput(VoiceProcessingRequest request) {
        log.info("Voice pipeline started | turnId={} | sessionId={}", request.getTurnId(), request.getSessionId());
        
        return pipeline.execute(request)
                .doOnSuccess(completedRequest -> log.info("Voice pipeline completed"));
    }
}
