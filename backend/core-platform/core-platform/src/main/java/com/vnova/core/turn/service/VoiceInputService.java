package com.vnova.core.turn.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.turn.dto.InputType;
import com.vnova.core.turn.dto.ProcessingState;
import com.vnova.core.turn.dto.TurnMetadata;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import com.vnova.core.turn.exception.SessionNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VoiceInputService {

    private static final Logger log = LoggerFactory.getLogger(VoiceInputService.class);
    private static final String STORAGE_DIR = "/tmp/voice-inputs/";
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB
    private static final List<String> ALLOWED_EXTENSIONS = List.of(".wav", ".mp3", ".m4a");

    private final VoiceOrchestratorService orchestrator;
    private final ObjectMapper objectMapper;

    public VoiceInputService(VoiceOrchestratorService orchestrator, ObjectMapper objectMapper) {
        this.orchestrator = orchestrator;
        this.objectMapper = objectMapper;
    }

    public Mono<TurnResponse> processVoiceFile(UUID sessionId, UUID correlationId, FilePart filePart, String metadataStr) {
        
        String filename = filePart.filename().toLowerCase();
        
        // Format Validation
        boolean isValidFormat = ALLOWED_EXTENSIONS.stream().anyMatch(filename::endsWith);
        if (!isValidFormat) {
            return Mono.error(new IllegalArgumentException("Unsupported audio format. Only wav, mp3, and m4a are allowed."));
        }

        UUID turnId = UUID.randomUUID();
        String extension = filename.substring(filename.lastIndexOf("."));
        String newFilename = turnId + "_" + Instant.now().toEpochMilli() + extension;
        Path targetPath = Paths.get(STORAGE_DIR, newFilename);

        return ensureDirectoryExists()
                .then(saveFileSafely(filePart, targetPath))
                .flatMap(savedPath -> {
                    // Size validation since we cannot accurately verify headers alone in chunked transfers
                    long size = targetPath.toFile().length();
                    if (size > MAX_FILE_SIZE) {
                        targetPath.toFile().delete();
                        return Mono.error(new IllegalArgumentException("File exceeds maximum size of 10MB."));
                    }

                    log.info("Voice input received | session={} | turn={} | format={} | size={}MB",
                            sessionId, turnId, extension.replace(".", ""), String.format("%.2f", size / (1024.0 * 1024.0)));

                    return createVoiceTurnRecord(sessionId, correlationId, turnId, targetPath.toString(), metadataStr);
                });
    }

    private Mono<Void> ensureDirectoryExists() {
        return Mono.fromCallable(() -> {
            File dir = new File(STORAGE_DIR);
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("Could not create storage directory: " + STORAGE_DIR);
            }
            return true;
        }).then();
    }

    private Mono<Path> saveFileSafely(FilePart filePart, Path targetPath) {
        return filePart.transferTo(targetPath).thenReturn(targetPath);
    }

    private Mono<TurnResponse> createVoiceTurnRecord(UUID sessionId, UUID correlationId, UUID turnId, String filePath, String metadataStr) {
        Map<String, Object> parsedMetadata = null;
        if (metadataStr != null && !metadataStr.isBlank()) {
            try {
                parsedMetadata = objectMapper.readValue(metadataStr, new com.fasterxml.jackson.core.type.TypeReference<>() {});
            } catch (JsonProcessingException e) {
                log.warn("Failed to parse metadata parameter for turn={}, defaulting to null", turnId);
            }
        }
        
        VoiceProcessingRequest request = new VoiceProcessingRequest(
            turnId, sessionId, correlationId, filePath, parsedMetadata, Instant.now()
        );
        
        return orchestrator.processVoiceInput(request)
            .map(completedRequest -> {
                String resultJson = "{}";
                if (completedRequest.getMetadata() != null && completedRequest.getMetadata().containsKey("intent_json")) {
                    resultJson = (String) completedRequest.getMetadata().get("intent_json");
                }
                return new TurnResponse(
                    completedRequest.getTurnId(),
                    completedRequest.getSessionId(),
                    com.vnova.core.turn.dto.ProcessingState.COMPLETED,
                    resultJson
                );
            });
    }
}
