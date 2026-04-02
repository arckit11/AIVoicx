package com.vnova.core.turn.controller;

import com.vnova.core.turn.service.VoiceOutputService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST Endpoint natively streaming generated audio back to the client natively.
 */
@RestController
@RequestMapping("/v1/voice/output")
public class VoiceOutputController {

    private final VoiceOutputService voiceOutputService;

    public VoiceOutputController(VoiceOutputService voiceOutputService) {
        this.voiceOutputService = voiceOutputService;
    }

    /**
     * Invokes TTS Resource Streaming dynamically guessing the headers structure.
     */
    @GetMapping("/{turnId}")
    public Mono<ResponseEntity<Resource>> streamAudioResponse(@PathVariable("turnId") UUID turnId) {
        return voiceOutputService.fetchAudioResponse(turnId)
                .map(resource -> {
                    String filename = resource.getFilename();
                    MediaType contentType = MediaType.parseMediaType(
                            filename != null && filename.endsWith(".mp3") ? "audio/mpeg" : "audio/wav"
                    );

                    return ResponseEntity.ok()
                            .contentType(contentType)
                            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                            .body(resource);
                });
    }
}
