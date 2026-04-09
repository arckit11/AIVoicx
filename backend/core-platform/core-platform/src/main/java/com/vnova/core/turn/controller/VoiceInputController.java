package com.vnova.core.turn.controller;

import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.api.dto.ApiResponse;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.service.VoiceInputService;

import reactor.core.publisher.Mono;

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
<<<<<<< HEAD
            @RequestParam(value = "metadata", required = false) String metadata
=======
            @RequestPart(value = "metadata", required = false) String metadata,
            @RequestPart(value = "upload_id", required = false) String uploadId,
            @RequestPart(value = "chunk_index", required = false) String chunkIndexStr,
            @RequestPart(value = "total_chunks", required = false) String totalChunksStr,
            @RequestPart(value = "checksum_sha256", required = false) String checksumSha256
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8
    ) {
        UUID correlationId = correlationIdHeader != null ? correlationIdHeader : UUID.randomUUID();
        UUID sessionId;
        try {
            sessionId = UUID.fromString(sessionIdStr);
        } catch (IllegalArgumentException e) {
            return Mono.error(new IllegalArgumentException("Invalid session_id UUID format"));
        }

        Integer chunkIndex = parseOptionalInt("chunk_index", chunkIndexStr);
        Integer totalChunks = parseOptionalInt("total_chunks", totalChunksStr);
        boolean isChunked = uploadId != null || chunkIndex != null || totalChunks != null;
        if (isChunked && (uploadId == null || uploadId.isBlank() || chunkIndex == null || totalChunks == null)) {
            return Mono.error(new IllegalArgumentException("upload_id, chunk_index, and total_chunks are required for chunked uploads"));
        }

        return voiceInputService.processVoiceFile(
                        sessionId,
                        correlationId,
                        audioFile,
                        metadata,
                        uploadId,
                        chunkIndex,
                        totalChunks,
                        checksumSha256
                )
                .map(response -> ResponseEntity.accepted().body(ApiResponse.success(response, correlationId)));
    }

    private Integer parseOptionalInt(String fieldName, String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a valid integer");
        }
    }
}
