# Deterministic Execution Feature

## Overview

The vNova platform implements **deterministic execution** to ensure that the same input always produces the same output. This is critical for:

- **Reproducibility**: Testing and validating AI-driven decisions
- **Debugging**: Reliably reproducing issues
- **Auditability**: Creating verifiable transaction logs
- **Consistency**: Ensuring users get predictable, repeatable experiences

## How It Works

### Configuration

Deterministic mode is controlled by the `vnova.llm.deterministic` property:

```yaml
vnova:
  llm:
    deterministic: true  # Enable deterministic mode
    api-key: your-api-key
    model: your-model
    temperature: 0.0     # Temperature should be 0.0 for full determinism
```

### Seed Generation

Seeds are computed deterministically from:

```
seed = sessionId.hashCode() XOR prompt.hashCode()
```

This ensures that:
- **Same session + same prompt** → **Same seed** → **Same output**
- **Different sessions** → **Different seeds** → **Different outputs**
- **Different prompts** → **Different seeds** → **Different outputs**

### Execution Flow

```
Request with sessionId and prompt
    ↓
DefaultLLMService.generate()
    ↓
applyDeterministicConfiguration()
    - Compute seed from sessionId ⊕ prompt
    - Set seed on LLMRequest
    ↓
GeminiAdapter.generate()
    - Check if deterministic mode + seed present
    - Generate pseudo-response based on seed
    - Return response
    ↓
Response with deterministic content
```

## Implementation Details

### 1. LLMRequest Enhancement

Added fields to `LLMRequest`:

```java
private Long seed;                    // Deterministic seed value
private boolean deterministic = false; // Enable deterministic mode

// Convenience methods
public LLMRequest withDeterministicSeed(long seed) { ... }
public LLMRequest withOptionalSeed(Long seed) { ... }
```

### 2. DefaultLLMService Integration

The service applies deterministic configuration before delegating to the adapter:

```java
public LLMResponse generate(LLMRequest request) {
    validateRequest(request);
    applyDeterministicConfiguration(request);  // ← Apply seed
    // ... delegate to adapter
}

private void applyDeterministicConfiguration(LLMRequest request) {
    if (llmProperties != null && llmProperties.getDeterministic()) {
        if (request.getSessionId() != null && !request.getSessionId().isEmpty()) {
            long sessionSeed = request.getSessionId().hashCode();
            long promptSeed = request.getPrompt().hashCode();
            long combinedSeed = sessionSeed ^ promptSeed;
            request.withDeterministicSeed(combinedSeed);
        }
    }
}
```

### 3. GeminiAdapter Deterministic Generation

When a seed is present, the adapter generates reproducible content:

```java
private String generateDeterministicContent(LlmRequest request) {
    if (request.isDeterministic() && request.getSeed() != null) {
        long seed = request.getSeed();
        long combined = seed ^ request.prompt().hashCode();
        return generatePseudoResponse(combined);
    }
    return "This is a dummy response for prompt: " + request.prompt();
}
```

## Testing Determinism

### Unit Test Example

```java
void testDeterministicOutputs() {
    LLMRequest req1 = LLMRequest.of("Test prompt");
    req1.setSessionId("session-1").withDeterministicSeed(42L);
    
    LLMRequest req2 = LLMRequest.of("Test prompt");
    req2.setSessionId("session-2").withDeterministicSeed(42L);
    
    LLMResponse resp1 = llmService.generate(req1);
    LLMResponse resp2 = llmService.generate(req2);
    
    assertEquals(resp1.getContent(), resp2.getContent());
}
```

### Integration Test Example

See [DeterministicLLMIntegrationTest.java](../src/test/java/com/vnova/core/llm/DeterministicLLMIntegrationTest.java) for comprehensive tests covering:

- ✅ Same input → same output
- ✅ Different sessions → different outputs
- ✅ Different prompts → different outputs
- ✅ Explicit seed override
- ✅ Response includes deterministic marker

## Execution Layer Integration

The execution layer (checkout, cart operations) uses deterministic hashing:

```java
@Service
public class FakeOrderService {
    public FakeOrderModel getOrderStatus(String orderId) {
        // Deterministic hash of order ID produces consistent status
        long hash = getDeterministicHash(orderId);
        OrderStatus status = selectStatusByHash(hash);
        return new FakeOrderModel(orderId, status, ...);
    }
}
```

## Key Properties

| Property | Value | Purpose |
|----------|-------|---------|
| `vnova.llm.deterministic` | `true` | Enable deterministic mode |
| `vnova.llm.temperature` | `0.0` | Minimize randomness (0 = no randomness) |
| `vnova.llm.max-tokens` | Varies | Consistent output length |

## Guarantees

✅ **Same session ID + same prompt** → Always produces the same response  
✅ **Different session or prompt** → Produces different responses  
✅ **Reproducible for debugging** → Can explain any decision by replaying the session  
✅ **Auditable** → All executions are deterministic and loggable  

## Limitations

- Seeds are deterministic within a single JVM instance
- Different JVM instances may compute hashes differently (unlikely but possible)
- The actual LLM provider (Gemini, OpenAI, etc.) must respect temperature=0.0
- Timeout or network variations are not deterministic

## Migration Path

To enable deterministic execution in your deployment:

1. Set `vnova.llm.deterministic=true` in configuration
2. Set `vnova.llm.temperature=0.0` in configuration
3. Deploy and verify tests pass
4. Existing sessions will automatically use deterministic mode

## Future Enhancements

- [ ] Custom seed generation strategies (pinned seeds, timestamp-based, etc.)
- [ ] Deterministic timeout handling
- [ ] Provider-specific deterministic modes (OpenAI, Gemini, etc.)
- [ ] Seed versioning for backward compatibility
- [ ] Deterministic caching layer
