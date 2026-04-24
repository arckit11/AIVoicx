package com.vnova.core.turn.pipeline.providers;

import com.vnova.core.turn.dto.TranscriptResult;
import com.vnova.core.turn.pipeline.SpeechToTextProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import reactor.core.publisher.Mono;

import java.io.File;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "vnova.stt.provider", havingValue = "elevenlabs")
public class ElevenLabsSttProvider implements SpeechToTextProvider {

    private final String apiKey;
    private final RestTemplate restTemplate;

    public ElevenLabsSttProvider(
            @Value("${vnova.elevenlabs.api-key:}") String apiKey,
            RestTemplate restTemplate) {
        this.apiKey = apiKey;
        this.restTemplate = restTemplate;
    }

    @Override
    public String getProviderName() {
        return "elevenlabs-stt";
    }

    @Override
    public Mono<TranscriptResult> transcribe(String audioFilePath) {
        return Mono.fromCallable(() -> {
            if (apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException("ElevenLabs API Key not configured");
            }

            File audioFile = new File(audioFilePath);
            if (!audioFile.exists()) {
                throw new IllegalArgumentException("Audio file not found: " + audioFilePath);
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);
            headers.set("xi-api-key", apiKey);

            MultipartBodyBuilder builder = new MultipartBodyBuilder();
            builder.part("file", new FileSystemResource(audioFile));
            builder.part("model_id", "scribe_v2");
            builder.part("language_code", "en");

            MultiValueMap<String, HttpEntity<?>> multipartBody = builder.build();
            HttpEntity<MultiValueMap<String, HttpEntity<?>>> requestEntity = new HttpEntity<>(multipartBody, headers);

            Map<String, Object> response = restTemplate.postForObject(
                    "https://api.elevenlabs.io/v1/speech-to-text",
                    requestEntity,
                    Map.class
            );

            if (response == null || !response.containsKey("text")) {
                throw new RuntimeException("Invalid response from ElevenLabs STT");
            }

            return new TranscriptResult((String) response.get("text"), 1.0, "en", 0L, "elevenlabs");
        });
    }
}
