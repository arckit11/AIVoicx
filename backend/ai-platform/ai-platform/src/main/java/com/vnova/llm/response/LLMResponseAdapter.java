package com.vnova.llm.response;

public interface LLMResponseAdapter {

    NormalizedLLMResponse adapt(String rawResponse);
}
