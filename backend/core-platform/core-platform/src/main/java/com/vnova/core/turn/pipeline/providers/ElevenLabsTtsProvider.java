package com.vnova.core.turn.pipeline.providers;

import com.vnova.core.turn.pipeline.TextToSpeechProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import reactor.core.publisher.Mono;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "vnova.tts.provider", havingValue = "elevenlabs")
public class ElevenLabsTtsProvider implements TextToSpeechProvider {

    private final String apiKey;
    private final String voiceId;
    private final RestTemplate restTemplate;

    public ElevenLabsTtsProvider(
            @Value("${vnova.elevenlabs.api-key:}") String apiKey,
            @Value("${vnova.elevenlabs.voice-id:JBFqnCBsd6RMkjVDRZzb}") String voiceId,
            RestTemplate restTemplate) {
        this.apiKey = apiKey;
        this.voiceId = voiceId;
        this.restTemplate = restTemplate;
    }

    @Override
    public Mono<String> synthesize(String text) {
        return Mono.fromCallable(() -> {
            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException("ElevenLabs API Key not configured");
            }

            HttpHeaders headers = new HttpHeaders();
            headers.set("xi-api-key", apiKey);
            headers.set("Content-Type", "application/json");

            Map<String, Object> body = Map.of(
                    "text", text,
                    "model_id", "eleven_multilingual_v2",
                    "voice_settings", Map.of(
                            "stability", 0.5,
                            "similarity_boost", 0.75,
                            "style", 0.0,
                            "use_speaker_boost", true
                    )
            );

            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            ResponseEntity<byte[]> response = restTemplate.exchange(
                    "https://api.elevenlabs.io/v1/text-to-speech/" + voiceId + "?output_format=mp3_44100_128",
                    HttpMethod.POST,
                    requestEntity,
                    byte[].class
            );

            byte[] audioBytes = response.getBody();
            if (audioBytes == null) {
                throw new RuntimeException("Empty audio response from ElevenLabs TTS");
            }

            Path storageDir = Paths.get("/tmp/voice-outputs");
            if (!Files.exists(storageDir)) {
                Files.createDirectories(storageDir);
            }

            String filename = UUID.randomUUID() + ".mp3";
            File outputFile = new File(storageDir.toFile(), filename);
            try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                fos.write(audioBytes);
            }

            return outputFile.getAbsolutePath();
        });
    }
}
