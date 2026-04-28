package com.vnova.core.turn.pipeline.providers;

import com.vnova.core.turn.pipeline.TextToSpeechProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.File;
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
    private final WebClient webClient;

    public ElevenLabsTtsProvider(
            @Value("${vnova.elevenlabs.api-key:}") String apiKey,
            @Value("${vnova.elevenlabs.voice-id:JBFqnCBsd6RMkjVDRZzb}") String voiceId,
            WebClient.Builder hardenedWebClientBuilder) {
        this.apiKey = apiKey;
        this.voiceId = voiceId;
        this.webClient = hardenedWebClientBuilder
                .baseUrl("https://api.elevenlabs.io")
                .defaultHeader("xi-api-key", apiKey)
                .build();
    }

    @Override
    public Mono<String> synthesize(String text) {
        if (apiKey == null || apiKey.isBlank()) {
            return Mono.error(new IllegalStateException("ElevenLabs API Key not configured"));
        }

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

        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/v1/text-to-speech/{voiceId}")
                        .queryParam("output_format", "mp3_44100_128")
                        .build(voiceId))
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .bodyValue(body)
                .retrieve()
                .bodyToMono(byte[].class)
                .switchIfEmpty(Mono.error(new RuntimeException("Empty audio response from ElevenLabs TTS")))
                .flatMap(this::storeAudioBytes);
    }

    private Mono<String> storeAudioBytes(byte[] audioBytes) {
        return Mono.fromCallable(() -> {
            Path storageDir = Paths.get("/tmp/voice-outputs");
            if (!Files.exists(storageDir)) {
                Files.createDirectories(storageDir);
            }

            String filename = UUID.randomUUID() + ".mp3";
            File outputFile = new File(storageDir.toFile(), filename);
            Files.write(outputFile.toPath(), audioBytes);
            return outputFile.getAbsolutePath();
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
