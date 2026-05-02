# RAG (Retrieval-Augmented Generation) Implementation Guide

## Overview

RAG integrates your database knowledge with the Gemini LLM to provide context-aware, data-informed responses. Instead of relying solely on the LLM's training data, RAG retrieves relevant information from your system and includes it in the prompt sent to Gemini.

## Architecture

```
User Query
    ↓
RAGService.retrieveContext()
    ├─→ Find relevant products (commerce_schema.product)
    ├─→ Retrieve conversation history (conversation_turns)
    └─→ Get user preferences (user_memory)
    ↓
Build augmented prompt with context
    ↓
LLMWithRAGService.generateWithRAG()
    ↓
Send augmented prompt to Gemini
    ↓
LLM Response
```

## Components

### 1. RAGService
**Location:** `com.vnova.core.rag.service.RAGService`

Main orchestrator for RAG operations:
- `retrieveContext()` - Async retrieval of products, conversation, and preferences
- `buildAugmentedPrompt()` - Injects context into the original prompt
- `retrieveAndAugmentPrompt()` - Combined async operation

**Usage:**
```java
Mono<String> augmentedPrompt = ragService.retrieveAndAugmentPrompt(
    tenantId,
    sessionId,
    userId,
    "What products do you have?"
);
```

### 2. RAGRepository
**Location:** `com.vnova.core.rag.repository.RAGRepository` (Interface)
**Implementation:** `RAGRepositoryImpl`

Queries the database for:
- **Products:** Keyword/semantic search on product name and description
- **Conversation History:** Last N conversation turns from the session
- **User Memory:** User preferences and memory records

**Queries:**
```sql
-- Products (with keyword matching and relevance ordering)
SELECT name, description, price FROM commerce_schema.product
WHERE tenant_id = ? AND (name ILIKE ? OR description ILIKE ?)
ORDER BY relevance DESC LIMIT 5

-- Conversation History
SELECT role, content FROM conversation_turns
WHERE tenant_id = ? AND session_id = ?
ORDER BY created_at DESC LIMIT 10

-- User Memory
SELECT memory_type, memory_data FROM user_memory
WHERE tenant_id = ? AND user_id = ?
LIMIT 5
```

### 3. LLMWithRAGService
**Location:** `com.vnova.core.llm.service.LLMWithRAGService`

Orchestrates RAG + LLM generation:
- `generateWithRAG()` - Async RAG-augmented generation
- `generateWithRAGSync()` - Synchronous wrapper

**Usage:**
```java
Mono<LLMResponse> response = llmWithRAGService.generateWithRAG(
    request,
    tenantId,
    sessionId,
    userId
);
```

## Integration Points

### In Controllers/Services

**Before:**
```java
// Old: LLM without context
LLMResponse response = llmAdapter.generate(request);
```

**After:**
```java
// New: LLM with RAG context
Mono<LLMResponse> response = llmWithRAGService.generateWithRAG(
    request,
    tenantId,
    sessionId,
    userId
);
```

### In Conversation Session Service

Modify `ConversationSessionService` to use RAG:

```java
@Service
public class ConversationSessionService {
    
    private final LLMWithRAGService llmWithRAGService;
    
    public Mono<ConversationResponse> processUserInput(
            UUID tenantId,
            UUID sessionId,
            String userId,
            String userMessage) {
        
        // Create LLM request
        LLMRequest request = LLMRequest.builder()
            .prompt(userMessage)
            .systemMessage("You are a helpful commerce assistant.")
            .maxTokens(2048)
            .temperature(0.7f)
            .build();
        
        // Generate response with RAG context
        return llmWithRAGService.generateWithRAG(request, tenantId, sessionId, userId)
            .flatMap(response -> {
                // Save conversation turn
                return saveTurn(tenantId, sessionId, userId, userMessage, response.getContent());
            });
    }
}
```

## Configuration

### Enable RAG in application.yml

```yaml
vnova:
  rag:
    enabled: true
    max-products-limit: 5
    max-history-limit: 10
    max-preferences-limit: 5
    prompt-augmentation-enabled: true
```

### Database Requirements

Ensure these tables exist (created by Flyway migrations):
- `commerce_schema.product` - Product catalog
- `conversation_turns` - Conversation history
- `user_memory` - User preferences
- `users` - User records
- `tenants` - Tenant isolation

## Performance Considerations

### Token Management
- Limited to 5 products, 10 turns, 5 preferences to avoid token explosion
- Augmented prompt typically adds 500-1000 tokens
- Monitor `LLMResponse.getTokenUsage()` for optimization

### Latency
- RAG retrieval: ~100-300ms (database queries)
- LLM generation: ~1000-5000ms (Gemini API)
- Total: ~1100-5300ms per request

### Optimization Tips
1. **Use indexes** on frequently queried columns:
   ```sql
   CREATE INDEX idx_product_name_search ON commerce_schema.product USING gin(name gin_trgm_ops);
   CREATE INDEX idx_conversation_turns_session ON conversation_turns(tenant_id, session_id, created_at);
   ```

2. **Cache frequently accessed data** (e.g., popular products)

3. **Batch queries** when possible using `Mono.zip()`

4. **Adjust limits** based on token budget:
   ```java
   ragRepository.findRelevantProducts(tenantId, query) // Can adjust LIMIT 5
   ```

## Error Handling

RAG is resilient - failures don't crash the system:

```java
.onErrorResume(ex -> {
    log.error("[RAG] Error retrieving context", ex);
    // Return empty context on error
    return Mono.just(new RAGResult(tenantId, sessionId, query, 
        List.of(), List.of(), List.of()));
});
```

If RAG fails, the LLM still responds using only the original prompt.

## Example Augmented Prompt

**Original:**
```
What electronics do you have?
```

**Augmented with RAG:**
```
## SYSTEM CONTEXT

### Available Products
- Product: Laptop - $999.99 - High-performance computing device
- Product: Smartphone - $599.99 - Latest model smartphone
- Product: Tablet - $399.99 - Portable touchscreen device

### Recent Conversation
User: What categories do you have?
Assistant: We have electronics, clothing, and home goods.

### User Preferences & Memory
- preferred_brand: Apple
- budget_range: $500-$1500

## USER QUERY

What electronics do you have?
```

Gemini now has rich context to provide a better, more personalized response.

## Testing

```java
@Test
void testRAGWithGemini() {
    UUID tenantId = UUID.randomUUID();
    UUID sessionId = UUID.randomUUID();
    String userId = "user123";
    
    LLMRequest request = LLMRequest.builder()
        .prompt("What products do you recommend?")
        .maxTokens(500)
        .build();
    
    LLMResponse response = llmWithRAGService.generateWithRAGSync(
        request, tenantId, sessionId, userId
    );
    
    assertNotNull(response.getContent());
    assertTrue(response.getContent().length() > 0);
}
```

## Next Steps

1. **Deploy RAG implementation**
2. **Update controllers** to use `LLMWithRAGService`
3. **Add database indexes** for performance
4. **Monitor token usage** in production
5. **Gather metrics** on response quality improvement
6. **Iterate on prompt augmentation** format based on results

## Troubleshooting

| Issue | Solution |
|-------|----------|
| No products retrieved | Check ILIKE query syntax, verify products exist in DB, add indexes |
| Augmented prompt too long | Reduce limits (max-products-limit, max-history-limit) |
| RAG queries timeout | Add indexes, optimize queries, increase timeout |
| Gemini sees no context | Verify RAG context is being injected, check augmented prompt format |
| User memory not found | Check user_memory table, verify user_id mapping |
