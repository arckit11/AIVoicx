package com.vnova.core.llm;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMService;
import com.vnova.core.llm.internal.DefaultLLMService;
import com.vnova.core.llm.internal.LLMAdapterFactory;

/**
 * Centralized LLM wiring configuration.
 *
 * <p>
 * This is the <b>single entry point</b> that wires the LLM subsystem.
 * It collects all {@link LLMAdapter} beans, feeds them into the
 * {@link LLMAdapterFactory}, selects the active adapter, and exposes
 * exactly one bean: {@link LLMService}.
 * </p>
 *
 * <h3>Why this exists</h3>
 * <ul>
 * <li>{@code LLMAdapterFactory} and {@code DefaultLLMService} live in
 * {@code com.vnova.core.llm.internal} to prevent platform code from
 * depending on them directly.</li>
 * <li>Platform components inject {@link LLMService} — the vendor-agnostic
 * contract — and never touch adapters, factories, or provider SDKs.</li>
 * <li>Adding a new provider requires only registering a new
 * {@link LLMAdapter} bean; this configuration picks it up
 * automatically.</li>
 * </ul>
 *
 * @see LLMService
 * @see LLMAdapter
 */
@Configuration
public class LLMConfiguration {

    private static final Logger log = LoggerFactory.getLogger(LLMConfiguration.class);

    /**
     * Builds the adapter factory from all discovered adapters.
     *
     * <p>
     * Package-private — only visible within the LLM package.
     * </p>
     */
    @Bean
    LLMAdapterFactory llmAdapterFactory(List<LLMAdapter> adapters) {
        log.info("[LLMConfiguration] Discovered {} LLMAdapter bean(s)", adapters.size());
        return new LLMAdapterFactory(adapters);
    }

    /**
     * Exposes the single {@link LLMService} bean used by all platform components.
     *
     * <p>
     * The active provider is determined by {@code vnova.llm.provider}
     * (defaulting to {@code GEMINI}). The factory looks up the matching
     * adapter and injects it into the service.
     * </p>
     *
     * @param factory            the adapter factory
     * @param activeProviderName the configured provider name
     *                           (from {@code vnova.llm.provider})
     * @return a fully-wired {@link LLMService}
     */
    @Bean
    public LLMService llmService(
            LLMAdapterFactory factory,
            @org.springframework.beans.factory.annotation.Value("${vnova.llm.provider:GEMINI}") String activeProviderName) {

        var provider = com.vnova.contracts.llm.LLMProvider.fromString(activeProviderName);
        var adapter = factory.getAdapter(provider);

        log.info("[LLMConfiguration] Active LLM provider: {} (adapter: {})",
                provider, adapter.getClass().getSimpleName());

        return new DefaultLLMService(adapter);
    }
}
