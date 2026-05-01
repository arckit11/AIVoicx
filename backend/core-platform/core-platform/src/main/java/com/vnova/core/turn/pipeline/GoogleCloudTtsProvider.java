package com.vnova.core.turn.pipeline;

import com.google.api.gax.core.FixedCredentialsProvider;
import com.google.api.gax.core.GoogleCredentialsProvider;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.texttospeech.v1.*;
import com.vnova.core.turn.exception.TtsProviderException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.UUID;

/**
 * Google Cloud Text-to-Speech provider.
 * Synthesizes speech using Google Cloud's high-quality neural voices.
 * Activated via application.yml: vnova.tts.provider=google-cloud
 */
@Component
@ConditionalOnProperty(name = "vnova.tts.provider", havingValue = "google-cloud")
public class GoogleCloudTtsProvider implements TextToSpeechProvider {

    private static final Logger log = LoggerFactory.getLogger(GoogleCloudTtsProvider.class);
    private static final String OUTPUT_DIR = System.getProperty("java.io.tmpdir") + "/voice-outputs";

    private volatile TextToSpeechClient ttsClient;
    private final String credentialsFile;
    private final String voiceName;
    private final String languageCode;
    private final AudioEncoding audioEncoding;
    private final double speakingRate;
    private final float pitch;

    public GoogleCloudTtsProvider(
            @Value("${google.cloud.credentials-file:}") String credentialsFile,
            @Value("${vnova.tts.voice-name:en-US-Neural2-C}") String voiceName,
            @Value("${vnova.tts.language-code:en-US}") String languageCode,
            @Value("${vnova.tts.audio-encoding:MP3}") String audioEncoding,
            @Value("${vnova.tts.speaking-rate:1.0}") double speakingRate,
            @Value("${vnova.tts.pitch:0.0}") float pitch
    ) throws IOException {
        this.credentialsFile = credentialsFile;
        this.voiceName = voiceName;
        this.languageCode = languageCode;
        this.audioEncoding = parseAudioEncoding(audioEncoding);
        this.speakingRate = speakingRate;
        this.pitch = pitch;

        // Ensure output directory exists
        try {
            Files.createDirectories(Paths.get(OUTPUT_DIR));
        } catch (IOException e) {
            log.warn("Failed to create output directory | path={} | error={}", OUTPUT_DIR, e.getMessage());
        }

        log.info("Initializing Google Cloud TTS provider | voice={} | language={} | encoding={} | speaking_rate={} | pitch={}",
                voiceName, languageCode, audioEncoding, speakingRate, pitch);
    }

    /**
     * Initializes the Google Cloud TTS client with proper credentials.
     */
    private TextToSpeechClient initializeClient(String credentialsFile) throws IOException {
        try {
            if (credentialsFile != null && !credentialsFile.isEmpty()) {
                // Use explicit credentials file
                GoogleCredentials credentials = GoogleCredentials.fromStream(
                        Files.newInputStream(Paths.get(credentialsFile))
                );
                return TextToSpeechClient.create(
                        TextToSpeechSettings.newBuilder()
                                .setCredentialsProvider(FixedCredentialsProvider.create(credentials))
                                .build()
                );
            } else {
                // Use default credentials (Application Default Credentials)
                return TextToSpeechClient.create();
            }
        } catch (IOException e) {
            log.error("Failed to initialize Google Cloud TTS client | error={}", e.getMessage(), e);
            throw new IllegalStateException("Cannot initialize Google Cloud TTS client", e);
        }
    }

    private TextToSpeechClient getOrCreateClient() throws IOException {
        TextToSpeechClient existingClient = ttsClient;
        if (existingClient != null) {
            return existingClient;
        }

        synchronized (this) {
            if (ttsClient == null) {
                ttsClient = initializeClient(credentialsFile);
            }
            return ttsClient;
        }
    }

    @Override
    public String getProviderName() {
        return "GOOGLE_CLOUD";
    }

    /**
     * Synthesizes text to speech using Google Cloud API.
     * Runs on I/O scheduler to avoid blocking the main reactor thread.
     */
    @Override
    public Mono<String> synthesize(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Mono.error(new TtsProviderException(
                    getProviderName(),
                    400,
                    "Text cannot be empty"
            ));
        }

        // Run synthesis on I/O scheduler (offload from reactor thread)
        return Mono.fromCallable(() -> synthesizeInternal(text))
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorMap(throwable -> {
                    if (throwable instanceof TtsProviderException) {
                        return throwable;
                    }
                    // Convert unexpected errors to TtsProviderException
                    int httpStatus = extractHttpStatus(throwable);
                    return new TtsProviderException(getProviderName(), httpStatus, throwable.getMessage());
                });
    }

    /**
     * Internal synchronous synthesis logic.
     */
    private String synthesizeInternal(String text) throws IOException {
        // Truncate text if exceeds Google Cloud limit (5000 characters)
        String textToBeSynthesized = text.length() > 5000 ? text.substring(0, 5000) : text;

        // Create voice selection request
        VoiceSelectionParams voice = VoiceSelectionParams.newBuilder()
                .setLanguageCode(languageCode)
                .setName(voiceName)
                .build();

        // Create audio configuration
        AudioConfig audioConfig = AudioConfig.newBuilder()
                .setAudioEncoding(audioEncoding)
                .setSpeakingRate(speakingRate)
                .setPitch(pitch)
                .build();

        // Create synthesis input
        SynthesisInput input = SynthesisInput.newBuilder()
                .setText(textToBeSynthesized)
                .build();

        // Create request
        SynthesizeSpeechRequest request = SynthesizeSpeechRequest.newBuilder()
                .setInput(input)
                .setVoice(voice)
                .setAudioConfig(audioConfig)
                .build();

        log.debug("Calling Google Cloud TTS API | text_length={} | voice={} | language={} | encoding={}",
                textToBeSynthesized.length(), voiceName, languageCode, audioEncoding);

        // Call API
        SynthesizeSpeechResponse response = getOrCreateClient().synthesizeSpeech(request);

        // Save audio to file
        String audioPath = saveAudioFile(response.getAudioContent().toByteArray());

        log.info("Google Cloud TTS synthesis successful | text_length={} | audio_path={} | audio_size={}",
                textToBeSynthesized.length(),
                audioPath,
                response.getAudioContent().size());

        return audioPath;
    }

    /**
     * Saves synthesized audio to disk and returns the file path.
     */
    private String saveAudioFile(byte[] audioContent) throws IOException {
        String audioId = UUID.randomUUID().toString();
        String filename = "gc_" + audioId + "_" + Instant.now().toEpochMilli() + ".mp3";
        File audioFile = new File(OUTPUT_DIR, filename);

        try (FileOutputStream fos = new FileOutputStream(audioFile)) {
            fos.write(audioContent);
        }

        return audioFile.getAbsolutePath();
    }

    /**
     * Parses audio encoding string to Google Cloud enum value.
     */
    private AudioEncoding parseAudioEncoding(String encoding) {
        return switch (encoding.toUpperCase()) {
            case "MP3" -> AudioEncoding.MP3;
            case "LINEAR_16", "LINEAR16" -> AudioEncoding.LINEAR16;
            case "OGG_OPUS" -> AudioEncoding.OGG_OPUS;
            case "MULAW" -> AudioEncoding.MULAW;
            case "ALAW" -> AudioEncoding.ALAW;
            default -> {
                log.warn("Unknown audio encoding {} | defaulting to MP3", encoding);
                yield AudioEncoding.MP3;
            }
        };
    }

    /**
     * Extracts HTTP status code from exception chain.
     * Returns 500 for generic errors, specific status if available.
     */
    private int extractHttpStatus(Throwable throwable) {
        if (throwable == null) {
            return 500;
        }

        String message = throwable.getMessage();
        if (message != null && message.contains("UNAUTHENTICATED")) {
            return 401;
        }
        if (message != null && message.contains("PERMISSION_DENIED")) {
            return 403;
        }
        if (message != null && message.contains("NOT_FOUND")) {
            return 404;
        }
        if (message != null && message.contains("INVALID_ARGUMENT")) {
            return 400;
        }
        if (message != null && message.contains("DEADLINE_EXCEEDED")) {
            return 504;
        }

        // Check cause chain
        if (throwable.getCause() != null) {
            return extractHttpStatus(throwable.getCause());
        }

        return 500;
    }

    /**
     * Gracefully shuts down the client.
     */
    public void close() {
        if (ttsClient != null) {
            try {
                ttsClient.close();
                log.info("Google Cloud TTS client closed");
            } catch (Exception e) {
                log.warn("Error closing Google Cloud TTS client | error={}", e.getMessage());
            }
        }
    }
}
