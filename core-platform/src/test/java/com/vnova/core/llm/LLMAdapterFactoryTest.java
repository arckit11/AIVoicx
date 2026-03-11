package com.vnova.core.llm;

import com.vnova.core.llm.internal.LLMAdapterFactory;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.vnova.contracts.llm.LLMAdapter;
import com.vnova.contracts.llm.LLMProvider;
import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;

/**
 * Unit tests for {@link LLMAdapterFactory}.
 */
class LLMAdapterFactoryTest {

    // ── Stub adapters ───────────────────────────────────────────

    private static LLMAdapter stubAdapter(LLMProvider provider) {
        return new LLMAdapter() {
            @Override
            public LLMProvider getProvider() {
                return provider;
            }

            @Override
            public LLMResponse generate(LLMRequest request) {
                return new LLMResponse();
            }

            @Override
            public java.util.concurrent.CompletableFuture<LLMResponse> generateAsync(LLMRequest request) {
                return java.util.concurrent.CompletableFuture.completedFuture(new LLMResponse());
            }
        };
    }

    // ── Tests ───────────────────────────────────────────────────

    @Test
    @DisplayName("getAdapter returns correct adapter for each registered provider")
    void getAdapter_returnsCorrectAdapter() {
        LLMAdapter gemini = stubAdapter(LLMProvider.GEMINI);
        LLMAdapter openai = stubAdapter(LLMProvider.OPENAI);

        LLMAdapterFactory factory = new LLMAdapterFactory(List.of(gemini, openai));

        assertSame(gemini, factory.getAdapter(LLMProvider.GEMINI));
        assertSame(openai, factory.getAdapter(LLMProvider.OPENAI));
    }

    @Test
    @DisplayName("getAdapter throws on unsupported provider")
    void getAdapter_throwsOnUnsupportedProvider() {
        LLMAdapterFactory factory = new LLMAdapterFactory(
                List.of(stubAdapter(LLMProvider.GEMINI)));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> factory.getAdapter(LLMProvider.LOCAL_MODEL));

        assertTrue(ex.getMessage().contains("LOCAL_MODEL"));
        assertTrue(ex.getMessage().contains("Available"));
    }

    @Test
    @DisplayName("getAdapter throws when provider is null")
    void getAdapter_throwsOnNull() {
        LLMAdapterFactory factory = new LLMAdapterFactory(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> factory.getAdapter(null));
    }

    @Test
    @DisplayName("Constructor throws on duplicate adapter for same provider")
    void constructor_throwsOnDuplicate() {
        LLMAdapter first = stubAdapter(LLMProvider.GEMINI);
        LLMAdapter second = stubAdapter(LLMProvider.GEMINI);

        assertThrows(IllegalStateException.class,
                () -> new LLMAdapterFactory(List.of(first, second)));
    }

    @Test
    @DisplayName("supportsProvider returns true for registered, false otherwise")
    void supportsProvider() {
        LLMAdapterFactory factory = new LLMAdapterFactory(
                List.of(stubAdapter(LLMProvider.OPENAI)));

        assertTrue(factory.supportsProvider(LLMProvider.OPENAI));
        assertFalse(factory.supportsProvider(LLMProvider.GEMINI));
        assertFalse(factory.supportsProvider(null));
    }

    @Test
    @DisplayName("getSupportedProviders returns all registered providers")
    void getSupportedProviders() {
        LLMAdapterFactory factory = new LLMAdapterFactory(
                List.of(stubAdapter(LLMProvider.GEMINI), stubAdapter(LLMProvider.OPENAI)));

        Set<LLMProvider> supported = factory.getSupportedProviders();

        assertEquals(2, supported.size());
        assertTrue(supported.contains(LLMProvider.GEMINI));
        assertTrue(supported.contains(LLMProvider.OPENAI));
    }

    @Test
    @DisplayName("Factory works with empty adapter list")
    void emptyAdapterList() {
        LLMAdapterFactory factory = new LLMAdapterFactory(List.of());

        assertTrue(factory.getSupportedProviders().isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> factory.getAdapter(LLMProvider.GEMINI));
    }
}
