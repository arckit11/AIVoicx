# VNova LLM Interface Contract

## Overview

The VNova AI platform uses a **vendor-agnostic LLM abstraction layer** located in the `shared-contracts` module under the `com.vnova.contracts.llm` package. 

### Purpose
The abstraction prevents vendor lock-in and isolates provider-specific API logic (e.g. OpenAI vs. Gemini vs. Local Models). The core cognitive logic in the `ai-platform` module writes its business rules against a unified contract. Adapters are responsible for mapping from this generic contract to the provider's specific REST/gRPC API.

---

## Core Components

### 1. `LLMRequest` (The Input)
A mutable POJO representing what the system wants the LLM to do.
- **Fields:** `prompt`, `systemMessage`, `sessionId`, `tenantId`, `maxTokens`, `temperature`, and an extensible `parameters` map.
- **Role:** Sent by the core engine. Carries instructions and conversation context identifiers.

### 2. `LLMResponse` (The Output)
A mutable POJO representing what the LLM generated.
- **Fields:** `content` (the text), `model` (e.g. `gpt-4o`), `providerName`, `tokenUsage` (prompt/completion breakdown), `latencyMs`, and extensible `metadata`.
- **Role:** Returned to the core engine. Provides both the result and observability metrics (latency, token costs).

### 3. `LLMService` (The Facade)
The high-level boundary interface interface used by business logic. 
- **Method:** `LLMResponse generate(LLMRequest request)`.
- **Role:** This is the dependency that gets injected into application logic.

### 4. `LLMAdapter` (The Bridge)
The interface that **each provider must implement**.
- **Methods:** `LLMProvider getProvider()` and `LLMResponse generate(LLMRequest request)`.
- **Role:** Sits behind `LLMService`. It is responsible for making the actual HTTP/network call to the vendor. 

### 5. `LLMProvider` (The Identifier)
An enum tracking supported vendors (`GEMINI`, `OPENAI`, `LOCAL_MODEL`).
- **Role:** Used in configuration files (e.g., `vnova.llm.provider=gemini`) and by the factory to select the correct `LLMAdapter` at runtime.

### 6. `LLMException` (The Error Standard)
A `RuntimeException` carrying a standardized `ErrorCode` (`LLM_TIMEOUT`, `LLM_RATE_LIMIT`, etc.).
- **Role:** Ensures the core logic handles failures uniformly without needing to catch vendor-specific SDK exceptions.

---

## Request & Response Flow

Here is how a prompt moves through the system:

1. **Initiation:** The `ai-platform` creates an `LLMRequest` with a prompt and context.
2. **Routing:** It calls `llmService.generate(request)`.
3. **Dispatching:** The service factory examines the configured `LLMProvider` and delegates to the matching `LLMAdapter` (e.g. `GeminiAdapter`).
4. **Translation (Request):** The adapter translates `LLMRequest` into a vendor-specific JSON/Object payload.
5. **Execution:** The adapter calls the provider over the network.
6. **Translation (Response):** The adapter translates the vendor's JSON result, token counts, and latency into an `LLMResponse`.
7. **Return:** The `LLMResponse` propagates back up to the core business logic.

---

## Implementing a New Model Adapter

Adding a new provider (e.g., Anthropic Claude) involves exactly three steps:

### 1. Register the Provider
Add the new vendor to the `LLMProvider` enum in `shared-contracts`:
```java
public enum LLMProvider {
    // ... existing ...
    ANTHROPIC("anthropic")
}
```

### 2. Create the Adapter
Create a new class implementing `LLMAdapter`. Isolate all vendor-specific SDKs, HTTP clients, and JSON mapping inside this class.

```java
@Service
public class AnthropicAdapter implements LLMAdapter {
    
    // Inject custom HTTP client or SDK
    private final WebClient anthropicClient;

    @Override
    public LLMProvider getProvider() {
        return LLMProvider.ANTHROPIC;
    }

    @Override
    public LLMResponse generate(LLMRequest request) {
        try {
            long start = System.currentTimeMillis();
            
            // 1. Map LLMRequest to Anthropic JSON payload
            // 2. Execute network call
            AnthropicNativeResponse nativeRes = executeNetworkCall(request);
            
            // 3. Map back to LLMResponse
            return new LLMResponse(
                nativeRes.getText(),
                "claude-3",
                "Anthropic",
                LLMResponse.TokenUsage.of(nativeRes.getInTokens(), nativeRes.getOutTokens()),
                System.currentTimeMillis() - start,
                null
            );
        } catch (WebClientResponseException e) {
            // Translate vendor error to standard LLMException
            if (e.getStatusCode().value() == 429) {
                throw new LLMException(ErrorCode.LLM_RATE_LIMIT, "Anthropic rate limit", e);
            }
            throw new LLMException(ErrorCode.LLM_PROVIDER_ERROR, "Anthropic error", e);
        }
    }
}
```

### 3. Configure the Platform
Update the configuration (e.g. `application.yml`) to point to the new provider:
```yaml
vnova:
  llm:
    provider: anthropic
    api-key: sk-ant-...
```
The factory will auto-route to `AnthropicAdapter` because `getProvider()` returns `ANTHROPIC`.
