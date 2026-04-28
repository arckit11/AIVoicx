package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.context.MdcContextUtil;
import com.vnova.ai.llm.security.SecretRedactionUtil;
import com.vnova.ai.llm.security.credentials.CredentialAccessException;
import com.vnova.ai.llm.security.credentials.LlmCredentialMetrics;
import com.vnova.ai.llm.security.credentials.LlmCredentialProvider;
import com.vnova.ai.llm.security.credentials.ProviderCredential;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class GeminiApiClient {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    private final WebClient webClient;
    private final LlmProperties llmProperties;
    private final LlmCredentialProvider credentialProvider;
    private final LlmCredentialMetrics credentialMetrics;

    @SuppressWarnings("null")
    public GeminiApiClient(
            WebClient.Builder builder,
            LlmProperties llmProperties,
            LlmCredentialProvider credentialProvider,
            LlmCredentialMetrics credentialMetrics,
            @Value("${vnova.llm.base-url:https://generativelanguage.googleapis.com}") String baseUrl
    ) {
        this.webClient = builder.baseUrl(baseUrl).build();
        this.llmProperties = llmProperties;
        this.credentialProvider = credentialProvider;
        this.credentialMetrics = credentialMetrics;
    }

    public Mono<GeminiDtos.GeminiGenerateResponse> generateContentReactive(
            String model,
            String prompt,
            String correlationId
    ) {
        return Mono.fromSupplier(() -> credentialProvider.getCredential("gemini", null))
                .flatMap(credential -> webClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .path("/v1beta/models/{model}:generateContent")
                                .queryParam(credential.queryParameterName(), credential.secret())
                                .build(model))
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .headers(headers -> {
                            if (correlationId != null && !correlationId.isBlank()) {
                                headers.add(CORRELATION_ID_HEADER, correlationId);
                            }
                        })
                        .bodyValue(payload(prompt))
                        .retrieve()
                        .onStatus(HttpStatusCode::is4xxClientError, response ->
                                response.bodyToMono(String.class).defaultIfEmpty("")
                                        .flatMap(body -> {
                                            if (response.statusCode().value() == 401 || response.statusCode().value() == 403) {
                                                credentialMetrics.recordAuthFailure("gemini");
                                                return Mono.error(new CredentialAccessException(
                                                        "Provider authentication failed for gemini"));
                                            }
                                            return Mono.error(new IllegalStateException(
                                                    "Gemini provider call failed: "
                                                            + SecretRedactionUtil.redactErrorMessage(body)));
                                        }))
                        .onStatus(HttpStatusCode::is5xxServerError, response ->
                                response.bodyToMono(String.class).defaultIfEmpty("")
                                        .flatMap(body -> Mono.error(new IllegalStateException(
                                                "Gemini provider call failed: "
                                                        + SecretRedactionUtil.redactErrorMessage(body)))))
                        .bodyToMono(GeminiDtos.GeminiGenerateResponse.class))
                .onErrorMap(CredentialAccessException.class, ex -> ex)
                .onErrorMap(ex -> !(ex instanceof CredentialAccessException),
                        ex -> new IllegalStateException(
                                "Gemini provider call failed: "
                                        + SecretRedactionUtil.redactErrorMessage(ex.getMessage()),
                                ex
                        ));
    }

    public GeminiDtos.GeminiGenerateResponse generateContent(String model, String prompt) {
        try {
            return generateContentReactive(model, prompt, MdcContextUtil.currentCorrelationId()).toFuture().join();
        } catch (CompletionException ex) {
            if (ex.getCause() instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw ex;
        }
    }

    private Map<String, Object> payload(String prompt) {
        return Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "maxOutputTokens", llmProperties.getMaxTokens(),
                        "temperature", llmProperties.getTemperature()
                )
        );
    }
}
