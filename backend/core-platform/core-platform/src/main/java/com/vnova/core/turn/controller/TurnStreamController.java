package com.vnova.core.turn.controller;

import com.vnova.core.turn.stream.StreamEventPayload;
import com.vnova.core.turn.stream.StreamEventType;
import com.vnova.core.turn.stream.TurnStreamRegistry;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * REST controller for streaming turn updates to clients via reactive SSE.
 */
@RestController
@RequestMapping("/v1/turns")
public class TurnStreamController {

    private static final Logger log = LoggerFactory.getLogger(TurnStreamController.class);

    private final TurnStreamRegistry streamRegistry;

    public TurnStreamController(TurnStreamRegistry streamRegistry) {
        this.streamRegistry = streamRegistry;
    }

    @GetMapping(value = "/{turnId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<StreamEventPayload>> streamTurnUpdates(@PathVariable("turnId") UUID turnId) {
        log.debug("New reactive SSE client connected | turn_id={}", turnId);

        StreamEventPayload initialPayload = new StreamEventPayload(
                turnId.toString(),
                StreamEventType.TURN_PROCESSING,
                "Turn processing started; waiting for LLM response"
        );

        return streamRegistry.openStream(turnId, initialPayload);
    }
}
