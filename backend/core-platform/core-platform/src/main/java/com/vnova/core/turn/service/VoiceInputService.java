package com.vnova.core.turn.service;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.session.repository.ConversationSessionRepository;
import com.vnova.core.turn.dto.ProcessingState;
import com.vnova.core.turn.dto.TurnResponse;
import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;

import reactor.core.publisher.Mono;

@Service
public class VoiceInputService {

    private static final Logger log = LoggerFactory.getLogger(VoiceInputService.class);
    private static final String STORAGE_DIR = "/tmp/voice-inputs";
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB
    private static final long MAX_CHUNK_SIZE = 2 * 1024 * 1024; // 2 MB
    private static final int MAX_TOTAL_CHUNKS = 2000;
    private static final Duration MAX_UPLOAD_AGE = Duration.ofMinutes(15);
    private static final List<String> ALLOWED_EXTENSIONS = List.of(".wav", ".mp3", ".m4a", ".pcm");

    private final VoiceOrchestratorService orchestrator;
    private final ObjectMapper objectMapper;
    private final ConversationSessionRepository sessionRepository;
    private final ConcurrentMap<String, ChunkUploadState> uploads = new ConcurrentHashMap<>();

    public VoiceInputService(
            VoiceOrchestratorService orchestrator,
            ObjectMapper objectMapper,
            ConversationSessionRepository sessionRepository) {
        this.orchestrator = orchestrator;
        this.objectMapper = objectMapper;
        this.sessionRepository = sessionRepository;
    }

    public Mono<TurnResponse> processVoiceFile(
            UUID sessionId,
            UUID correlationId,
            FilePart filePart,
            String metadataStr,
            String uploadId,
            Integer chunkIndex,
            Integer totalChunks,
            String checksumSha256
    ) {
        String extension;
        try {
            extension = resolveExtension(filePart.filename());
            validateExtensionAndContentType(extension, filePart);
        } catch (IllegalArgumentException ex) {
            return Mono.error(ex);
        }

        if (uploadId != null) {
            return handleChunkUpload(sessionId, correlationId, filePart, metadataStr, uploadId, chunkIndex, totalChunks, checksumSha256, extension);
        }

        UUID turnId = UUID.randomUUID();
        Path targetPath = Paths.get(STORAGE_DIR, turnId + "_" + Instant.now().toEpochMilli() + extension);
        long startNs = System.nanoTime();

        return ensureDirectoryExists(Paths.get(STORAGE_DIR))
                .then(saveFileSafely(filePart, targetPath))
                .flatMap(savedPath -> Mono.fromCallable(() -> {
                    validateStoredFile(savedPath, extension, checksumSha256);
                    long size = Files.size(savedPath);
                    log.info("Voice input received | session={} | turn={} | format={} | size={}MB",
                            sessionId, turnId, extension.replace(".", ""), String.format("%.2f", size / (1024.0 * 1024.0)));
                    return savedPath;
                }))
                .flatMap(savedPath -> {
                    Duration readyTime = Duration.ofNanos(System.nanoTime() - startNs);
                    log.debug("Voice input ready for pipeline | turn={} | elapsedMs={}", turnId, readyTime.toMillis());
                    return createVoiceTurnRecord(sessionId, correlationId, turnId, savedPath.toString(), metadataStr);
                });
    }

    private Mono<TurnResponse> handleChunkUpload(
            UUID sessionId,
            UUID correlationId,
            FilePart filePart,
            String metadataStr,
            String uploadId,
            Integer chunkIndex,
            Integer totalChunks,
            String checksumSha256,
            String extension
    ) {
        if (chunkIndex == null || totalChunks == null) {
            return Mono.error(new IllegalArgumentException("chunk_index and total_chunks are required for chunked uploads"));
        }
        if (chunkIndex < 1 || totalChunks < 1) {
            return Mono.error(new IllegalArgumentException("chunk_index and total_chunks must be positive"));
        }
        if (totalChunks > MAX_TOTAL_CHUNKS) {
            return Mono.error(new IllegalArgumentException("total_chunks exceeds maximum allowed"));
        }

        ChunkUploadState state = uploads.compute(uploadId, (key, existing) -> {
            if (existing != null) {
                return existing;
            }
            Path chunkDir = Paths.get(STORAGE_DIR, "chunks", uploadId);
            return new ChunkUploadState(uploadId, sessionId, correlationId, UUID.randomUUID(), totalChunks, extension, chunkDir, Instant.now(), metadataStr, checksumSha256);
        });

        try {
            validateChunkState(state, sessionId, totalChunks, extension, chunkIndex, checksumSha256, metadataStr);
        } catch (IllegalArgumentException ex) {
            cleanupUploadState(uploadId, state);
            return Mono.error(ex);
        }

        Path chunkPath = state.chunkDir.resolve(String.format("%05d.part", chunkIndex));
        return ensureDirectoryExists(state.chunkDir)
                .then(saveFileSafely(filePart, chunkPath))
                .flatMap(savedPath -> Mono.fromCallable(() -> {
                    long chunkSize = Files.size(savedPath);
                    if (chunkSize == 0) {
                        Files.deleteIfExists(savedPath);
                        throw new IllegalArgumentException("Chunk is empty");
                    }
                    if (chunkSize > MAX_CHUNK_SIZE) {
                        Files.deleteIfExists(savedPath);
                        throw new IllegalArgumentException("Chunk exceeds maximum size of " + (MAX_CHUNK_SIZE / (1024 * 1024)) + "MB");
                    }
                    updateChunkState(state, chunkIndex, chunkSize);
                    return chunkSize;
                }))
                .flatMap(chunkSize -> {
                    log.info("Voice chunk received | upload={} | session={} | turn={} | chunk={}/{} | size={}KB",
                            uploadId, sessionId, state.turnId, chunkIndex, totalChunks, String.format("%.2f", chunkSize / 1024.0));
                    if (chunkIndex < totalChunks) {
                        // Fetch tenantId from session for observability
                        return sessionRepository.findById(sessionId)
                                .map(session -> new TurnResponse(
                                        state.turnId,
                                        sessionId,
                                        session.getTenantId(),
                                        ProcessingState.QUEUED,
                                        "Chunk " + chunkIndex + " of " + totalChunks + " received"))
                                .defaultIfEmpty(new TurnResponse(
                                        state.turnId,
                                        sessionId,
                                        UUID.randomUUID(), // Fallback if session not found
                                        ProcessingState.QUEUED,
                                        "Chunk " + chunkIndex + " of " + totalChunks + " received"));
                    }
                    return assembleAndProcessUpload(state);
                })
                .onErrorResume(ex -> {
                    cleanupUploadState(uploadId, state);
                    return Mono.error(ex);
                });
    }

    private void validateChunkState(
            ChunkUploadState state,
            UUID sessionId,
            int totalChunks,
            String extension,
            int chunkIndex,
            String checksumSha256,
            String metadataStr
    ) {
        synchronized (state) {
            if (Duration.between(state.lastUpdated, Instant.now()).compareTo(MAX_UPLOAD_AGE) > 0) {
                throw new IllegalArgumentException("Upload expired; please restart upload");
            }
            if (!state.sessionId.equals(sessionId)) {
                throw new IllegalArgumentException("upload_id is already associated with a different session");
            }
            if (state.totalChunks != totalChunks) {
                throw new IllegalArgumentException("total_chunks mismatch for upload_id");
            }
            if (!state.extension.equals(extension)) {
                throw new IllegalArgumentException("Audio format mismatch for upload_id");
            }
            if (chunkIndex != state.expectedNextIndex) {
                throw new IllegalArgumentException("Out-of-order chunk; expected " + state.expectedNextIndex);
            }
            if (metadataStr != null && state.metadataStr == null) {
                state.metadataStr = metadataStr;
            }
            if (checksumSha256 != null && !checksumSha256.isBlank()) {
                if (state.checksumSha256 != null && !state.checksumSha256.equalsIgnoreCase(checksumSha256.trim())) {
                    throw new IllegalArgumentException("checksum_sha256 does not match earlier chunks");
                }
                state.checksumSha256 = checksumSha256;
            }
        }
    }

    private void updateChunkState(ChunkUploadState state, int chunkIndex, long chunkSize) {
        synchronized (state) {
            if (chunkIndex != state.expectedNextIndex) {
                throw new IllegalArgumentException("Out-of-order chunk; expected " + state.expectedNextIndex);
            }
            state.expectedNextIndex++;
            state.lastUpdated = Instant.now();
            state.totalBytes += chunkSize;
            if (state.totalBytes > MAX_FILE_SIZE) {
                throw new IllegalArgumentException("Upload exceeds maximum size of 10MB");
            }
        }
    }

    private Mono<TurnResponse> assembleAndProcessUpload(ChunkUploadState state) {
        Path assembledPath = Paths.get(STORAGE_DIR, state.turnId + "_" + Instant.now().toEpochMilli() + state.extension);

        return Mono.fromCallable(() -> {
                    assembleChunks(state, assembledPath);
                    validateStoredFile(assembledPath, state.extension, state.checksumSha256);
                    return assembledPath;
                })
                .flatMap(savedPath -> {
                    log.info("Voice upload assembled | upload={} | session={} | turn={} | elapsedMs={}",
                            state.uploadId, state.sessionId, state.turnId, Duration.between(state.createdAt, Instant.now()).toMillis());
                    return createVoiceTurnRecord(state.sessionId, state.correlationId, state.turnId, savedPath.toString(), state.metadataStr);
                })
                .doFinally(signalType -> cleanupUploadState(state.uploadId, state));
    }

    private void assembleChunks(ChunkUploadState state, Path assembledPath) throws IOException {
        try (OutputStream outputStream = new BufferedOutputStream(Files.newOutputStream(assembledPath))) {
            for (int index = 1; index <= state.totalChunks; index++) {
                Path chunkPath = state.chunkDir.resolve(String.format("%05d.part", index));
                if (!Files.exists(chunkPath)) {
                    throw new IllegalArgumentException("Missing chunk " + index + " for upload");
                }
                try (InputStream inputStream = new BufferedInputStream(Files.newInputStream(chunkPath))) {
                    inputStream.transferTo(outputStream);
                }
            }
        }
    }

    private void cleanupUploadState(String uploadId, ChunkUploadState state) {
        uploads.remove(uploadId, state);
        try {
            if (Files.exists(state.chunkDir)) {
                try (java.util.stream.Stream<Path> stream = Files.list(state.chunkDir)) {
                    stream.forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ex) {
                            log.warn("Failed to delete chunk file {}", path, ex);
                        }
                    });
                }
                Files.deleteIfExists(state.chunkDir);
            }
        } catch (IOException ex) {
            log.warn("Failed to cleanup chunk directory {}", state.chunkDir, ex);
        }
    }

    private void validateStoredFile(Path storedPath, String extension, String checksumSha256) throws IOException {
        long size = Files.size(storedPath);
        if (size == 0) {
            Files.deleteIfExists(storedPath);
            throw new IllegalArgumentException("Uploaded audio file is empty");
        }
        if (size > MAX_FILE_SIZE) {
            Files.deleteIfExists(storedPath);
            throw new IllegalArgumentException("File exceeds maximum size of 10MB");
        }
        validateAudioHeader(storedPath, extension);
        if (checksumSha256 != null && !checksumSha256.isBlank()) {
            validateChecksum(storedPath, checksumSha256);
        }
    }

    private void validateAudioHeader(Path storedPath, String extension) throws IOException {
        byte[] header = new byte[12];
        int read;
        try (InputStream inputStream = new BufferedInputStream(Files.newInputStream(storedPath))) {
            read = inputStream.read(header);
        }
        if (read < 4) {
            throw new IllegalArgumentException("Audio file header is too short");
        }
        if (".wav".equals(extension)) {
            if (read < 12 || !matchesHeader(header, 0, "RIFF") || !matchesHeader(header, 8, "WAVE")) {
                throw new IllegalArgumentException("Invalid WAV header");
            }
        } else if (".mp3".equals(extension)) {
            if (!matchesHeader(header, 0, "ID3") && !hasMp3FrameSync(header)) {
                throw new IllegalArgumentException("Invalid MP3 header");
            }
        } else if (".m4a".equals(extension)) {
            if (read < 12 || !matchesHeader(header, 4, "ftyp")) {
                throw new IllegalArgumentException("Invalid M4A header");
            }
        } else if (".pcm".equals(extension)) {
            if (read < 2) {
                throw new IllegalArgumentException("Invalid PCM data");
            }
        }
    }

    private boolean matchesHeader(byte[] header, int offset, String token) {
        byte[] expected = token.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        if (offset + expected.length > header.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (header[offset + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean hasMp3FrameSync(byte[] header) {
        if (header.length < 2) {
            return false;
        }
        int first = header[0] & 0xFF;
        int second = header[1] & 0xFF;
        return first == 0xFF && (second & 0xE0) == 0xE0;
    }

    private void validateChecksum(Path storedPath, String expectedSha256) throws IOException {
        String normalizedExpected = expectedSha256.trim().toLowerCase(Locale.ROOT);
        String actual = computeSha256(storedPath);
        if (!actual.equals(normalizedExpected)) {
            throw new IllegalArgumentException("Checksum mismatch for uploaded audio");
        }
    }

    private String computeSha256(Path storedPath) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
        try (InputStream inputStream = new BufferedInputStream(Files.newInputStream(storedPath))) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = inputStream.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        byte[] hashed = digest.digest();
        StringBuilder builder = new StringBuilder(hashed.length * 2);
        for (byte b : hashed) {
            builder.append(String.format("%02x", b));
        }
        return builder.toString();
    }

    private void validateExtensionAndContentType(String extension, FilePart filePart) {
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported audio format. Only wav, mp3, m4a, and pcm are allowed.");
        }
        MediaType contentType = filePart.headers().getContentType();
        if (contentType == null) {
            return;
        }
        List<MediaType> allowedTypes = allowedMediaTypes(extension);
        boolean matches = allowedTypes.stream().anyMatch(allowed -> allowed.includes(contentType));
        if (!matches) {
            throw new IllegalArgumentException("Content-Type does not match file extension");
        }
    }

    private List<MediaType> allowedMediaTypes(String extension) {
        return switch (extension) {
            case ".wav" -> List.of(MediaType.valueOf("audio/wav"), MediaType.valueOf("audio/x-wav"), MediaType.valueOf("audio/wave"), MediaType.APPLICATION_OCTET_STREAM);
            case ".mp3" -> List.of(MediaType.valueOf("audio/mpeg"), MediaType.valueOf("audio/mp3"), MediaType.APPLICATION_OCTET_STREAM);
            case ".m4a" -> List.of(MediaType.valueOf("audio/mp4"), MediaType.valueOf("audio/m4a"), MediaType.APPLICATION_OCTET_STREAM);
            case ".pcm" -> List.of(MediaType.valueOf("audio/L16"), MediaType.valueOf("audio/pcm"), MediaType.APPLICATION_OCTET_STREAM);
            default -> List.of();
        };
    }

    private String resolveExtension(String filename) {
        if (filename == null) {
            throw new IllegalArgumentException("Audio filename is required");
        }
        String lowered = filename.toLowerCase(Locale.ROOT);
        int dotIndex = lowered.lastIndexOf('.');
        if (dotIndex < 0) {
            throw new IllegalArgumentException("Audio filename must include an extension");
        }
        return lowered.substring(dotIndex);
    }

    private Mono<Void> ensureDirectoryExists(Path path) {
        return Mono.fromCallable(() -> {
            Files.createDirectories(path);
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
                parsedMetadata = objectMapper.readValue(metadataStr, new TypeReference<>() {});
            } catch (JsonProcessingException e) {
                log.warn("Failed to parse metadata parameter for turn={}, defaulting to null", turnId);
            }
        }

        VoiceProcessingRequest request = new VoiceProcessingRequest(
                turnId, sessionId, correlationId, filePath, parsedMetadata, Instant.now()
        );

        return orchestrator.processVoiceInput(request)
<<<<<<< HEAD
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
=======
                .flatMap(completedRequest ->
                        // Fetch tenantId from session for observability
                        sessionRepository.findById(completedRequest.getSessionId())
                                .map(session -> new TurnResponse(
                                        completedRequest.getTurnId(),
                                        completedRequest.getSessionId(),
                                        session.getTenantId(),
                                        ProcessingState.QUEUED,
                                        "Voice turn processing initiated"))
                                .defaultIfEmpty(new TurnResponse(
                                        completedRequest.getTurnId(),
                                        completedRequest.getSessionId(),
                                        UUID.randomUUID(), // Fallback if session not found
                                        ProcessingState.QUEUED,
                                        "Voice turn processing initiated"))
                );
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c
    }

    private static final class ChunkUploadState {
        private final String uploadId;
        private final UUID sessionId;
        private final UUID correlationId;
        private final UUID turnId;
        private final int totalChunks;
        private final String extension;
        private final Path chunkDir;
        private final Instant createdAt;
        private Instant lastUpdated;
        private int expectedNextIndex;
        private long totalBytes;
        private String metadataStr;
        private String checksumSha256;

        private ChunkUploadState(
                String uploadId,
                UUID sessionId,
                UUID correlationId,
                UUID turnId,
                int totalChunks,
                String extension,
                Path chunkDir,
                Instant createdAt,
                String metadataStr,
                String checksumSha256
        ) {
            this.uploadId = uploadId;
            this.sessionId = sessionId;
            this.correlationId = correlationId;
            this.turnId = turnId;
            this.totalChunks = totalChunks;
            this.extension = extension;
            this.chunkDir = chunkDir;
            this.createdAt = createdAt;
            this.lastUpdated = createdAt;
            this.expectedNextIndex = 1;
            this.totalBytes = 0;
            this.metadataStr = metadataStr;
            this.checksumSha256 = checksumSha256;
        }
    }
}
