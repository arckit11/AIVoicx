package com.vnova.ai.llm.provider.gemini;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.context.MdcContextUtil;
import com.vnova.ai.llm.security.credentials.CredentialAccessException;
import com.vnova.ai.llm.security.credentials.LlmCredentialMetrics;
import com.vnova.ai.llm.security.credentials.LlmCredentialProvider;
import com.vnova.ai.llm.security.credentials.ProviderCredential;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.MDC;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeminiApiClientCredentialIntegrationTest {

    private HttpServer server;
    private int port;
    private AtomicReference<String> lastQuery;
    private AtomicReference<String> lastCorrelationHeader;
    private AtomicInteger statusCode;
    private AtomicInteger requestCount;

    @BeforeEach
    void setUp() throws IOException {
        lastQuery = new AtomicReference<>("");
        lastCorrelationHeader = new AtomicReference<>("");
        statusCode = new AtomicInteger(200);
        requestCount = new AtomicInteger(0);
        server = HttpServer.create(new InetSocketAddress(0), 0);
        port = server.getAddress().getPort();
        server.createContext("/v1beta/models/gemini-2.5-flash:generateContent", this::handleRequest);
        server.start();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
        MDC.clear();
    }

    @Test
    void providerClient_usesCredentialProviderSecret() {
        LlmCredentialProvider credentialProvider = Mockito.mock(LlmCredentialProvider.class);
        when(credentialProvider.getCredential("gemini", null))
                .thenReturn(new ProviderCredential(
                        "gemini",
                        "key",
                        "credential-secret",
                        Instant.now(),
                        Instant.now().plusSeconds(300)
                ));

        LlmProperties properties = llmProperties();
        GeminiApiClient client = new GeminiApiClient(
                RestClient.builder(),
                properties,
                credentialProvider,
                new LlmCredentialMetrics(new SimpleMeterRegistry()),
                "http://localhost:" + port
        );

        GeminiDtos.GeminiGenerateResponse response = client.generateContent("gemini-2.5-flash", "hello");

        verify(credentialProvider).getCredential("gemini", null);
        assertThat(URLDecoder.decode(lastQuery.get(), StandardCharsets.UTF_8))
                .contains("key=credential-secret");
        assertThat(response.responseId).isEqualTo("resp-1");
    }

    @Test
    void authFailure_raisesCredentialAccessExceptionAndMetric() {
        statusCode.set(401);

        LlmCredentialProvider credentialProvider = Mockito.mock(LlmCredentialProvider.class);
        when(credentialProvider.getCredential("gemini", null))
                .thenReturn(new ProviderCredential(
                        "gemini",
                        "key",
                        "credential-secret",
                        Instant.now(),
                        Instant.now().plusSeconds(300)
                ));

        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        GeminiApiClient client = new GeminiApiClient(
                RestClient.builder(),
                llmProperties(),
                credentialProvider,
                new LlmCredentialMetrics(registry),
                "http://localhost:" + port
        );

        assertThatThrownBy(() -> client.generateContent("gemini-2.5-flash", "hello"))
                .isInstanceOf(CredentialAccessException.class)
                .hasMessageContaining("authentication failed");

        assertThat(registry.get("llm_provider_auth_failures_total")
                .tag("provider", "gemini")
                .counter()
                .count()).isEqualTo(1.0);
    }

    @Test
    void credentialLoadingFailure_isControlledAndSkipsProviderCall() {
        LlmCredentialProvider credentialProvider = Mockito.mock(LlmCredentialProvider.class);
        when(credentialProvider.getCredential("gemini", null))
                .thenThrow(new CredentialAccessException("Missing credential for provider gemini"));

        GeminiApiClient client = new GeminiApiClient(
                RestClient.builder(),
                llmProperties(),
                credentialProvider,
                new LlmCredentialMetrics(new SimpleMeterRegistry()),
                "http://localhost:" + port
        );

        assertThatThrownBy(() -> client.generateContent("gemini-2.5-flash", "hello"))
                .isInstanceOf(CredentialAccessException.class)
                .hasMessageContaining("Missing credential");

        assertThat(requestCount.get()).isEqualTo(0);
    }

    @Test
    void correlationIdFromMdc_propagatesToProviderHeader() {
        LlmCredentialProvider credentialProvider = Mockito.mock(LlmCredentialProvider.class);
        when(credentialProvider.getCredential("gemini", null))
                .thenReturn(new ProviderCredential(
                        "gemini",
                        "key",
                        "credential-secret",
                        Instant.now(),
                        Instant.now().plusSeconds(300)
                ));

        GeminiApiClient client = new GeminiApiClient(
                RestClient.builder(),
                llmProperties(),
                credentialProvider,
                new LlmCredentialMetrics(new SimpleMeterRegistry()),
                "http://localhost:" + port
        );

        MDC.put(MdcContextUtil.CORRELATION_ID, "corr-123");
        client.generateContent("gemini-2.5-flash", "hello");

        assertThat(lastCorrelationHeader.get()).isEqualTo("corr-123");
    }

    private void handleRequest(HttpExchange exchange) throws IOException {
        requestCount.incrementAndGet();
        lastQuery.set(exchange.getRequestURI().getRawQuery());
        lastCorrelationHeader.set(exchange.getRequestHeaders().getFirst("X-Correlation-Id"));

        int code = statusCode.get();
        byte[] bytes;
        if (code == 200) {
            String body = """
                    {
                      \"candidates\": [
                        {
                          \"content\": {
                            \"parts\": [{\"text\": \"ok\"}]
                          }
                        }
                      ],
                      \"usageMetadata\": {
                        \"promptTokenCount\": 1,
                        \"candidatesTokenCount\": 1,
                        \"totalTokenCount\": 2
                      },
                      \"responseId\": \"resp-1\"
                    }
                    """;
            bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
        } else {
            bytes = "{\"error\":\"unauthorized\"}".getBytes(StandardCharsets.UTF_8);
        }

        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private LlmProperties llmProperties() {
        LlmProperties properties = new LlmProperties();
        properties.setApiKey("unused-direct-key");
        properties.setModel("gemini-2.5-flash");
        properties.setMaxTokens(256);
        properties.setTemperature(0.1);
        return properties;
    }
}
