package com.vnova.core.turn.pipeline.providers;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.turn.dto.TranscriptResult;
import com.vnova.core.turn.exception.SttProviderException;
import com.vnova.core.turn.pipeline.SpeechToTextProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Map;

/**
 * STT provider backed by the Google Cloud Speech-to-Text REST API (v1).
 * Sends base64-encoded audio to {@code POST https://speech.googleapis.com/v1/speech:recognize}
 * and normalizes the response into a {@link TranscriptResult}.
 */
@Component
@ConditionalOnExpression(
        "'${vnova.stt.provider:stub}' == 'google' or '${vnova.stt.provider:stub}' == 'google-cloud'")
public class GoogleCloudSttProvider implements SpeechToTextProvider {

    private static final Logger log = LoggerFactory.getLogger(GoogleCloudSttProvider.class);
    private static final String GOOGLE_STT_URL = "https://speech.googleapis.com/v1/speech:recognize";

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String languageCode;

    public GoogleCloudSttProvider(
            WebClient.Builder webClientBuilder,
            ObjectMapper objectMapper,
            @Value("${vnova.stt.google.api-key:}") String apiKey,
            @Value("${vnova.stt.google.language-code:en-US}") String languageCode
    ) {
        this.webClient = webClientBuilder
                .baseUrl(GOOGLE_STT_URL + "?key=" + apiKey)
                .build();
        this.objectMapper = objectMapper;
        this.languageCode = languageCode;
    }

    @Override
    public String getProviderName() {
        return "google-cloud-stt";
    }

    @Override
    public Mono<TranscriptResult> transcribe(String audioFilePath) {
        File audioFile = new File(audioFilePath);
        String filename = audioFile.getName();

        log.info("Google Cloud STT request | file={} | language={}", filename, languageCode);

        return Mono.fromCallable(() -> encodeAudioToBase64(audioFile))
                .flatMap(base64Audio -> {
                    String encoding = resolveEncoding(filename);

                    Map<String, Object> requestBody = Map.of(
                            "config", Map.of(
                                    "encoding", encoding,
                                    "languageCode", languageCode,
                                    "enableAutomaticPunctuation", true
                            ),
                            "audio", Map.of(
                                    "content", base64Audio
                            )
                    );

                    return webClient.post()
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(requestBody)
                            .retrieve()
                            .onStatus(HttpStatusCode::isError, response ->
                                    response.bodyToMono(String.class)
                                            .flatMap(body -> Mono.error(new SttProviderException(
                                                    getProviderName(),
                                                    response.statusCode().value(),
                                                    "Google Cloud STT API error: " + body
                                            )))
                            )
                            .bodyToMono(String.class);
                })
                .flatMap(responseBody -> parseGoogleResponse(responseBody, filename));
    }

    private String encodeAudioToBase64(File audioFile) {
        try {
            byte[] audioBytes = Files.readAllBytes(audioFile.toPath());
            return Base64.getEncoder().encodeToString(audioBytes);
        } catch (IOException e) {
            throw new SttProviderException(getProviderName(), 500,
                    "Failed to read audio file for base64 encoding: " + audioFile.getName(), e);
        }
    }

    private String resolveEncoding(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".wav")) return "LINEAR16";
        if (lower.endsWith(".mp3")) return "MP3";
        if (lower.endsWith(".m4a")) return "MP3"; // Google treats M4A under MP3 encoding
        return "ENCODING_UNSPECIFIED";
    }

    private Mono<TranscriptResult> parseGoogleResponse(String responseBody, String filename) {
        try {
            JsonNode json = objectMapper.readTree(responseBody);
            JsonNode results = json.path("results");

            if (results.isMissingNode() || !results.isArray() || results.isEmpty()) {
                log.warn("Google Cloud STT returned empty results | file={}", filename);
                return Mono.just(new TranscriptResult("", 0.0, languageCode, 0L, getProviderName()));
            }

            JsonNode firstAlternative = results.get(0).path("alternatives").get(0);
            String transcript = firstAlternative.path("transcript").asText("");
            double confidence = firstAlternative.path("confidence").asDouble(0.0);

            TranscriptResult result = new TranscriptResult(
                    transcript,
                    confidence,
                    languageCode,
                    0L, // Google REST v1 does not return total duration in synchronous mode
                    getProviderName()
            );

            log.info("Google Cloud STT completed | text_length={} | confidence={} | language={}",
                    transcript.length(), confidence, languageCode);

            return Mono.just(result);
        } catch (Exception e) {
            return Mono.error(new SttProviderException(
                    getProviderName(), 500,
                    "Failed to parse Google Cloud STT response", e
            ));
        }
    }
}
