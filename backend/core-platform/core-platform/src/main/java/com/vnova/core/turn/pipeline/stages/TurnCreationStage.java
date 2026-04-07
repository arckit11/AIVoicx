package com.vnova.core.turn.pipeline.stages;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.turn.dto.InputType;
import com.vnova.core.turn.dto.TurnMetadata;
import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.VoicePipelineStage;
import com.vnova.core.turn.service.TurnService;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class TurnCreationStage implements VoicePipelineStage {

    private final TurnService turnService;
    private final ObjectMapper objectMapper;

    public TurnCreationStage(TurnService turnService, ObjectMapper objectMapper) {
        this.turnService = turnService;
        this.objectMapper = objectMapper;
    }

    @Override
    public String getStageName() {
        return "TURN_CREATION";
    }

    @Override
    public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
        TurnMetadata parsedMetadata = null;
        if (request.getMetadata() != null) {
            parsedMetadata = objectMapper.convertValue(request.getMetadata(), TurnMetadata.class);
        }

        return turnService.createTurnInternal(
                request.getSessionId(),
                request.getCorrelationId(),
                request.getTurnId(),
                InputType.VOICE,
                request.getAudioFilePath(),
                parsedMetadata
        ).thenReturn(request);
    }
}
