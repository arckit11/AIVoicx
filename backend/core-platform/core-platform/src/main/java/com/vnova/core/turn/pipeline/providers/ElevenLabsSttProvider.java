package com.vnova.core.turn.pipeline.providers;

import com.vnova.core.turn.dto.TranscriptResult;
import com.vnova.core.turn.pipeline.SpeechToTextProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.File;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "vnova.stt.provider", havingValue = "elevenlabs")
public class ElevenLabsSttProvider implements SpeechToTextProvider {

    private final String apiKey;
    private final WebClient webClient;

    public ElevenLabsSttProvider(
            @Value("${vnova.elevenlabs.api-key:}") String apiKey,
            WebClient.Builder hardenedWebClientBuilder) {
        this.apiKey = apiKey;
        this.webClient = hardenedWebClientBuilder
                .baseUrl("https://api.elevenlabs.io")
                .defaultHeader("xi-api-key", apiKey)
                .build();
    }

    @Override
    public String getProviderName() {
        return "elevenlabs-stt";
    }

    @Override
    public Mono<TranscriptResult> transcribe(String audioFilePath) {
        if (apiKey == null || apiKey.isBlank()) {
            return Mono.error(new IllegalStateException("ElevenLabs API Key not configured"));
        }

        File audioFile = new File(audioFilePath);
        if (!audioFile.exists()) {
            return Mono.error(new IllegalArgumentException("Audio file not found: " + audioFilePath));
        }

        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new FileSystemResource(audioFile));
        builder.part("model_id", "scribe_v2");
        builder.part("language_code", "en");

        MultiValueMap<String, org.springframework.http.HttpEntity<?>> multipartBody = builder.build();

        return webClient.post()
                .uri("/v1/speech-to-text")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.MULTIPART_FORM_DATA_VALUE)
                .body(BodyInserters.fromMultipartData(multipartBody))
                .retrieve()
                .bodyToMono(Map.class)
                .cast(Map.class)
                .flatMap(response -> {
                    if (!response.containsKey("text")) {
                        return Mono.error(new RuntimeException("Invalid response from ElevenLabs STT"));
                    }

                    return Mono.just(new TranscriptResult(
                            String.valueOf(response.get("text")),
                            1.0,
                            "en",
                            0L,
                            "elevenlabs"));
                });
    }
}
