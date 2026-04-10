package com.vnova.core.turn.pipeline.stages;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.turn.dto.InputType;
import com.vnova.core.turn.dto.TurnMetadata;
import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.pipeline.VoicePipelineStage;
import com.vnova.core.turn.service.TurnService;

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

        String inputContent = request.getAudioFilePath();
        if (request.getMetadata() != null && request.getMetadata().containsKey("transcript")) {
            inputContent = (String) request.getMetadata().get("transcript");
        }

        com.vnova.core.turn.dto.CreateTurnRequest createReq = new com.vnova.core.turn.dto.CreateTurnRequest(
                request.getSessionId(),
                InputType.VOICE,
<<<<<<< HEAD
                inputContent,
                parsedMetadata
        );

        return turnService.processTurn(createReq, request.getCorrelationId(), request.getTurnId())
                .map(response -> {
                    // Inject the JSON intent into the context so TTS can use it if needed
                    if (request.getMetadata() == null) {
                        request.setMetadata(new java.util.HashMap<>());
                    }
                    request.getMetadata().put("intent_json", response.message());
                    return request;
                });
=======
                request.getAudioFilePath(),
                parsedMetadata,
                request.getSynthesizedAudioPath()
        ).thenReturn(request);
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
    }
}
