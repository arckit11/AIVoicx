package com.vnova.core.turn.controller;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.turn.dto.TurnStreamEvent;
import com.vnova.core.turn.service.TurnService;

import reactor.core.publisher.Flux;

/**
 * REST Controller for streaming turn updates to clients via Server-Sent Events (SSE).
 */
@RestController
@RequestMapping("/v1/turns")
@CrossOrigin(origins = {"http://localhost:5173", "http://localhost:5174", "http://localhost:5175", "http://localhost:5176", "http://localhost:5177", "http://localhost:3000"})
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
