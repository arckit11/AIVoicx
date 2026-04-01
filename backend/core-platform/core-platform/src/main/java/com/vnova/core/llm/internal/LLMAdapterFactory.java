package com.vnova.core.llm.internal;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Collections;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMProvider;

/**
 * Factory that resolves the correct {@link LLMAdapter} for a given
 * {@link LLMProvider}.
 *
 * <p>
 * <b>INTERNAL</b> — platform components must not use this class directly.
 * It is wired by {@link com.vnova.core.llm.LLMConfiguration} to select
 * the active adapter and inject it into {@link DefaultLLMService}.
 * </p>
 *
 * <p>
 * Instead of hard-coding a {@code switch} statement, this factory
 * <b>auto-discovers</b> every {@link LLMAdapter} bean and indexes them
 * by their {@link LLMAdapter#getProvider()} value. Adding support for a
 * new provider is a single step: register a new {@code LLMAdapter} bean.
 * </p>
 *
 * @see LLMAdapter
 * @see LLMProvider
 */
public class LLMAdapterFactory {

    private static final Logger log = LoggerFactory.getLogger(LLMAdapterFactory.class);

    private final Map<LLMProvider, LLMAdapter> adaptersByProvider;

    /**
     * Accepts all available adapters and indexes them by provider for O(1) lookup.
     *
     * @param adapters all available adapter beans
     * @throws IllegalStateException if two adapters claim the same provider
     */
    public LLMAdapterFactory(List<LLMAdapter> adapters) {
        this.adaptersByProvider = new EnumMap<>(LLMProvider.class);

        for (LLMAdapter adapter : adapters) {
            LLMProvider provider = adapter.getProvider();
            LLMAdapter existing = adaptersByProvider.put(provider, adapter);

            if (existing != null) {
                throw new IllegalStateException(
                        "Duplicate LLMAdapter registered for provider " + provider
                                + ": [" + existing.getClass().getSimpleName()
                                + "] and [" + adapter.getClass().getSimpleName() + "]");
            }

            log.info("[LLMAdapterFactory] Registered adapter for provider {}: {}",
                    provider, adapter.getClass().getSimpleName());
        }

        log.info("[LLMAdapterFactory] Initialized with {} adapter(s): {}",
                adaptersByProvider.size(), adaptersByProvider.keySet());
    }

    /**
     * Returns the adapter for the given provider.
     *
     * @param provider the LLM provider to look up
     * @return the matching {@link LLMAdapter}
     * @throws IllegalArgumentException if {@code provider} is null or unsupported
     */
    public LLMAdapter getAdapter(LLMProvider provider) {
        if (provider == null) {
            throw new IllegalArgumentException("LLMProvider must not be null");
        }

        LLMAdapter adapter = adaptersByProvider.get(provider);
        if (adapter == null) {
            throw new IllegalArgumentException(
                    "No LLMAdapter registered for provider: " + provider
                            + ". Available: " + adaptersByProvider.keySet());
        }

        return adapter;
    }

    /**
     * Returns {@code true} if an adapter exists for the given provider.
     */
    public boolean supportsProvider(LLMProvider provider) {
        return provider != null && adaptersByProvider.containsKey(provider);
    }

    /**
     * Returns an unmodifiable view of all registered providers.
     */
    public Set<LLMProvider> getSupportedProviders() {
        return Collections.unmodifiableSet(adaptersByProvider.keySet());
    }
}
