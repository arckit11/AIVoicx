package com.vnova.core.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;
import reactor.util.retry.Retry;

/**
 * ✅ OUTBOUND CLIENT HARDENING
 * Enforces TLS, timeouts, and retry policies for all outbound connections.
 */
@Configuration
@EnableConfigurationProperties(ClientHardeningProperties.class)
public class ClientHardeningConfig {

    private final ClientHardeningProperties properties;

    public ClientHardeningConfig(ClientHardeningProperties properties) {
        this.properties = properties;
    }

    @Bean
    public WebClient.Builder hardenedWebClientBuilder() {
        // ✅ Connection pooling with limits
        ConnectionProvider provider = ConnectionProvider.builder("custom")
                .maxConnections(properties.getMaxConnections())
                .maxIdleTime(Duration.ofSeconds(properties.getMaxIdleTimeSeconds()))
                .pendingAcquireTimeout(Duration.ofSeconds(properties.getAcquireTimeoutSeconds()))
                .build();

        // ✅ Enforce HTTPS only, add timeouts and retry
        HttpClient httpClient = HttpClient.create(provider)
                .secure(spec -> {
                    try {
                        spec.sslContext(io.netty.handler.ssl.SslContextBuilder.forClient()
                            .protocols("TLSv1.2", "TLSv1.3")
                            .build());
                    } catch (javax.net.ssl.SSLException e) {
                        throw new RuntimeException("Failed to build SSL context for outbound client", e);
                    }
                })
                .responseTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        (int) Duration.ofSeconds(properties.getConnectTimeoutSeconds()).toMillis());

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                // ✅ Add retry with exponential backoff
                .filter((request, next) ->
                        next.exchange(request)
                                .retryWhen(Retry.backoff(properties.getRetryAttempts(),
                                        Duration.ofMillis(properties.getRetryDelayMs()))
                                        .filter(throwable -> isRetryable(throwable)))
                );
    }

    private boolean isRetryable(Throwable throwable) {
        // Retry on timeout and connection errors
        return throwable instanceof java.util.concurrent.TimeoutException ||
               throwable instanceof java.io.IOException ||
               throwable instanceof reactor.netty.channel.AbortedException;
    }
}

/**
 * Configuration properties for outbound client hardening.
 */
@ConfigurationProperties("vnova.client.hardening")
class ClientHardeningProperties {
    private int maxConnections = 100;
    private int maxIdleTimeSeconds = 60;
    private int acquireTimeoutSeconds = 30;
    private int connectTimeoutSeconds = 10;
    private int readTimeoutSeconds = 30;
    private int retryAttempts = 3;
    private long retryDelayMs = 100;

    // Getters and setters
    public int getMaxConnections() { return maxConnections; }
    public void setMaxConnections(int maxConnections) { this.maxConnections = maxConnections; }

    public int getMaxIdleTimeSeconds() { return maxIdleTimeSeconds; }
    public void setMaxIdleTimeSeconds(int maxIdleTimeSeconds) { this.maxIdleTimeSeconds = maxIdleTimeSeconds; }

    public int getAcquireTimeoutSeconds() { return acquireTimeoutSeconds; }
    public void setAcquireTimeoutSeconds(int acquireTimeoutSeconds) { this.acquireTimeoutSeconds = acquireTimeoutSeconds; }

    public int getConnectTimeoutSeconds() { return connectTimeoutSeconds; }
    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) { this.connectTimeoutSeconds = connectTimeoutSeconds; }

    public int getReadTimeoutSeconds() { return readTimeoutSeconds; }
    public void setReadTimeoutSeconds(int readTimeoutSeconds) { this.readTimeoutSeconds = readTimeoutSeconds; }

    public int getRetryAttempts() { return retryAttempts; }
    public void setRetryAttempts(int retryAttempts) { this.retryAttempts = retryAttempts; }

    public long getRetryDelayMs() { return retryDelayMs; }
    public void setRetryDelayMs(long retryDelayMs) { this.retryDelayMs = retryDelayMs; }
}
