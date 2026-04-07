package com.vnova.core.turn.pipeline.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.turn.dto.TranscriptResult;
import com.vnova.core.turn.exception.SttProviderException;
import com.vnova.core.turn.pipeline.SpeechToTextProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.File;

/**
 * STT provider backed by the OpenAI Whisper API.
 * Sends audio files to {@code POST https://api.openai.com/v1/audio/transcriptions}
 * and normalizes the response into a {@link TranscriptResult}.
 */
@Component
@ConditionalOnProperty(name = "vnova.stt.provider", havingValue = "openai")
public class OpenAiWhisperSttProvider implements SpeechToTextProvider {

    private static final Logger log = LoggerFactory.getLogger(OpenAiWhisperSttProvider.class);
    private static final String WHISPER_API_URL = "https://api.openai.com/v1/audio/transcriptions";

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String model;

    public OpenAiWhisperSttProvider(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${vnova.stt.openai.api-key}") String apiKey,
            @Value("${vnova.stt.openai.model:whisper-1}") String model
    ) {
        this.webClient = webClientBuilder
                .baseUrl(WHISPER_API_URL)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
        this.objectMapper = objectMapper;
        this.model = model;
    }

    @Override
    public String getProviderName() {
        return "openai-whisper";
    }

    @Override
    public Mono<TranscriptResult> transcribe(String audioFilePath) {
        File audioFile = new File(audioFilePath);
        String filename = audioFile.getName();

        log.info("OpenAI Whisper STT request | file={} | model={}", filename, model);

        MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
        bodyBuilder.part("file", new FileSystemResource(audioFile))
                .filename(filename);
        bodyBuilder.part("model", model);

        return webClient.post()
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(bodyBuilder.build()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response ->
                        response.bodyToMono(String.class)
                                .flatMap(body -> Mono.error(new SttProviderException(
                                        getProviderName(),
                                        response.statusCode().value(),
                                        "OpenAI Whisper API error: " + body
                                )))
                )
                .bodyToMono(String.class)
                .flatMap(responseBody -> {
                    try {
                        JsonNode json = objectMapper.readTree(responseBody);
                        String text = json.path("text").asText("");
                        double duration = json.path("duration").asDouble(0.0);
                        String language = json.path("language").asText("en");

                        TranscriptResult result = new TranscriptResult(
                                text,
                                1.0, // Whisper does not return a confidence score
                                language,
                                (long) (duration * 1000),
                                getProviderName()
                        );

                        log.info("OpenAI Whisper STT completed | text_length={} | duration={}ms | language={}",
                                text.length(), result.durationMs(), language);

                        return Mono.just(result);
                    } catch (Exception e) {
                        return Mono.error(new SttProviderException(
                                getProviderName(), 500,
                                "Failed to parse OpenAI Whisper response", e
                        ));
                    }
                });
    }
}
