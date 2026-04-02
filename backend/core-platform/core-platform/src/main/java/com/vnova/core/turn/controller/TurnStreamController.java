package com.vnova.core.turn.controller;

import com.vnova.core.turn.dto.TurnStreamEvent;
import com.vnova.core.turn.service.TurnService;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.UUID;

/**
 * REST Controller for streaming turn updates to clients via Server-Sent Events (SSE).
 */
@RestController
@RequestMapping("/v1/turns")
public class TurnStreamController {

    private final TurnService turnService;

    public TurnStreamController(TurnService turnService) {
        this.turnService = turnService;
    }

    /**
     * Streams continuous process state updates for a specific conversation turn.
     *
     * @param turnId the unique identifier of the target turn
     * @return a Flux streaming ServerSentEvents wrapping TurnStreamEvent models
     */
    @GetMapping(value = "/{turnId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<TurnStreamEvent>> streamTurnUpdates(@PathVariable("turnId") UUID turnId) {
        return turnService.streamTurnUpdates(turnId);
    }
}
