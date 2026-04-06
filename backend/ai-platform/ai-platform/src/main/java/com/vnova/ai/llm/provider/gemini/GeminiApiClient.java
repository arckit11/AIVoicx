package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.context.MdcContextUtil;
import com.vnova.ai.llm.security.SecretRedactionUtil;
import com.vnova.ai.llm.security.credentials.CredentialAccessException;
import com.vnova.ai.llm.security.credentials.LlmCredentialMetrics;
import com.vnova.ai.llm.security.credentials.LlmCredentialProvider;
import com.vnova.ai.llm.security.credentials.ProviderCredential;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

@Component
public class GeminiApiClient {

    private static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

    private final RestClient restClient;
    private final LlmProperties llmProperties;
    private final LlmCredentialProvider credentialProvider;
    private final LlmCredentialMetrics credentialMetrics;

    @SuppressWarnings("null")
    public GeminiApiClient(
            RestClient.Builder builder,
            LlmProperties llmProperties,
            LlmCredentialProvider credentialProvider,
            LlmCredentialMetrics credentialMetrics,
            @Value("${vnova.llm.base-url:https://generativelanguage.googleapis.com}") String baseUrl
    ) {
        this.restClient = builder.baseUrl(baseUrl).build();
        this.llmProperties = llmProperties;
        this.credentialProvider = credentialProvider;
        this.credentialMetrics = credentialMetrics;
    }

    @SuppressWarnings("null")
    public GeminiDtos.GeminiGenerateResponse generateContent(String model, String prompt) {
        ProviderCredential credential = credentialProvider.getCredential("gemini", null);

        Map<String, Object> payload = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                        "maxOutputTokens", llmProperties.getMaxTokens(),
                        "temperature", llmProperties.getTemperature()
                )
        );

        try {
            RestClient.RequestBodySpec requestSpec = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1beta/models/{model}:generateContent")
                            .queryParam(credential.queryParameterName(), credential.secret())
                            .build(model))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);

            String correlationId = MdcContextUtil.currentCorrelationId();
            if (correlationId != null && !correlationId.isBlank()) {
                requestSpec = requestSpec.header(CORRELATION_ID_HEADER, correlationId);
            }

            return requestSpec
                    .body(payload)
                    .retrieve()
                    .body(GeminiDtos.GeminiGenerateResponse.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().is4xxClientError()
                    && (ex.getStatusCode().value() == 401 || ex.getStatusCode().value() == 403)) {
                credentialMetrics.recordAuthFailure("gemini");
                throw new CredentialAccessException("Provider authentication failed for gemini");
            }
            throw new RestClientException(
                    "Gemini provider call failed: " + SecretRedactionUtil.redactErrorMessage(ex.getMessage())
            );
        } catch (RestClientException ex) {
            throw new RestClientException(
                    "Gemini provider call failed: " + SecretRedactionUtil.redactErrorMessage(ex.getMessage())
            );
        }
    }
}
