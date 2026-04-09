package com.vnova.core.turn.controller;

import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.service.VoiceInputService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Controller receiving chunked multipart audio streams mapped to native Voice sessions.
 */
@RestController
@RequestMapping("/v1/voice")
public class VoiceInputController {

    private final VoiceInputService voiceInputService;

    public VoiceInputController(VoiceInputService voiceInputService) {
        this.voiceInputService = voiceInputService;
    }

    /**
     * Processes multipart audio payloads for voice turn generation.
     * Triggers file verification natively avoiding arbitrary disk writes.
     */
    @PostMapping(value = "/input", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<ApiResponse<TurnResponse>>> receiveVoiceInput(
            @RequestHeader(value = "X-Correlation-ID", required = false) UUID correlationIdHeader,
            @RequestParam("session_id") String sessionIdStr,
            @RequestPart("audio_file") FilePart audioFile,
            @RequestParam(value = "metadata", required = false) String metadata
    ) {
        UUID correlationId = correlationIdHeader != null ? correlationIdHeader : UUID.randomUUID();
        UUID sessionId;
        try {
            sessionId = UUID.fromString(sessionIdStr);
        } catch (IllegalArgumentException e) {
            return Mono.error(new IllegalArgumentException("Invalid session_id UUID format"));
        }

        return voiceInputService.processVoiceFile(sessionId, correlationId, audioFile, metadata)
                .map(response -> ResponseEntity.accepted().body(ApiResponse.success(response, correlationId)));
    }
}
