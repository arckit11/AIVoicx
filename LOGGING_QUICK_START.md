# Turn Lifecycle Structured Logging - Developer Quick Start

## TL;DR

For observability on turn operations, use `TurnLoggingContext`:

```java
// Create context with turn metadata
TurnLoggingContext ctx = TurnLoggingContext.create(turnId, sessionId, tenantId);

// Log lifecycle events
ctx.logTurnRequested(log, correlationId, inputType);
ctx.logTurnQueued(log);
ctx.logTurnProcessingStart(log);

// For intermediate processing stages
ctx.markStageStart("MY_CUSTOM_STAGE");
// ... do work ...
long stageLatency = ctx.getStageLatencyMs();

// Log completion or failure
ctx.logTurnCompleted(log, intent, action, confidence);
ctx.logTurnFailed(log, "REASON_CODE", "Error details", retryCount);

// Always cleanup when done
ctx.cleanup();
```

## Available MDC Keys

These are automatically set by `TurnLoggingContext`:

```java
public static final String TURN_ID = "turnId";
public static final String SESSION_ID = "sessionId";
public static final String TENANT_ID = "tenantId";
public static final String STAGE_NAME = "stageName";
public static final String LATENCY_MS = "latencyMs";
public static final String REQUEST_ID = "requestId";
public static final String FAILURE_REASON = "failureReason";
public static final String ERROR_MESSAGE = "errorMessage";
public static final String RETRY_COUNT = "retryCount";
```

## Usage Patterns

### Pattern 1: Request Processing (Controller)

```java
@PostMapping
public Mono<ResponseEntity<ApiResponse<Response>>> handleRequest(
        @RequestHeader(required = false) UUID correlationId,
        @Valid @RequestBody Request request) {
    
    return service.process(request, correlationId)
            .map(result -> {
                TurnLoggingContext ctx = TurnLoggingContext.create(
                        result.getTurnId(),
                        result.getSessionId(),
                        result.getTenantId());
                try {
                    ctx.logTurnRequested(log, correlationId, 
                        request.getType().toString());
                    ctx.logTurnQueued(log);
                    return ResponseEntity.accepted().body(ApiResponse.success(result));
                } finally {
                    ctx.cleanup();
                }
            });
}
```

### Pattern 2: Multi-Stage Processing (Worker)

```java
private void processWithStages(UUID turnId) {
    TurnLoggingContext ctx = null;
    try {
        TurnEntity turn = fetchTurn(turnId);
        ctx = TurnLoggingContext.create(turnId, turn.getSessionId(), turn.getTenantId());
        ctx.logTurnProcessingStart(log);
        
        // Stage 1: Data fetching
        ctx.markStageStart("DATA_FETCH");
        MyData data = fetchData();
        log.debug("Data fetched in {}ms", ctx.getStageLatencyMs());
        
        // Stage 2: Processing
        ctx.markStageStart("BUSINESS_LOGIC");
        Result result = processData(data);
        log.debug("Processing took {}ms", ctx.getStageLatencyMs());
        
        // Success
        ctx.logTurnCompleted(log, result.getIntent(), result.getAction(), result.getConfidence());
        
    } catch (Exception e) {
        if (ctx != null) {
            ctx.logTurnFailed(log, "PROCESSING_ERROR", e.getMessage(), 0);
        }
    } finally {
        if (ctx != null) ctx.cleanup();
    }
}
```

### Pattern 3: Retry Logic

```java
private void processWithRetry(UUID turnId, int retryCount) {
    TurnLoggingContext ctx = null;
    try {
        TurnEntity turn = fetchTurn(turnId);
        ctx = TurnLoggingContext.create(turnId, turn.getSessionId(), turn.getTenantId());
        
        // ... processing ...
        
    } catch (TransientException e) {
        if (retryCount < MAX_RETRIES) {
            ctx.logRetryAttempt(log, retryCount + 1, MAX_RETRIES, e.getMessage());
            backoff();
            processWithRetry(turnId, retryCount + 1);
        } else {
            ctx.logTurnFailed(log, "MAX_RETRIES_EXCEEDED", 
                "Failed after " + MAX_RETRIES + " retries: " + e.getMessage(), 
                MAX_RETRIES);
        }
    } finally {
        if (ctx != null) ctx.cleanup();
    }
}
```

### Pattern 4: Non-Turn Context (Regular Logging)

When you don't have turn context but still want structured logging:

```java
// Regular SLF4J logging still works
log.info("Processing request | session_id={} | item_count={}", 
    sessionId, items.size());

// Or manually set MDC
MDC.put("customField", value);
try {
    log.info("Processing...");
} finally {
    MDC.remove("customField");
}
```

## Latency Measurement

### Single-Stage Latency

```java
ctx.markStageStart("MY_OPERATION");
// ... do work ...
long latency = ctx.getStageLatencyMs();
log.debug("Operation took {}ms", latency);
```

### Multi-Stage Latency Tracking

```java
// Total elapsed since context creation
long totalLatency = ctx.getTotalLatencyMs();

// Per-stage latency
ctx.markStageStart("STAGE_A");
// ... work ...
long latencyA = ctx.getStageLatencyMs(); // Time in STAGE_A only

ctx.markStageStart("STAGE_B");
// ... work ...
long latencyB = ctx.getStageLatencyMs(); // Time in STAGE_B only

// Total includes both stages + time between
long total = ctx.getTotalLatencyMs();
```

## Logging Levels

```java
// INFO - Recommend for stage transitions and final outcomes
log.info("Turn processing completed | intent={} | action={}", intent, action);

// DEBUG - Use for intermediate steps and data
log.debug("Fetched {} records in {}ms", count, latency);

// WARN - Transient issues that might resolve
ctx.logRetryAttempt(log, 2, 3, "Timeout");

// ERROR - Permanent failures
ctx.logTurnFailed(log, "VALIDATION_FAILED", "Invalid enum value", 0);
```

## Common Failure Reasons

Standardized failure reason codes:

- `VALIDATION_ERROR` - Input validation or business logic validation failed
- `LLM_ERROR` - AI Platform call failed
- `TIMEOUT` - Operation exceeded time limit
- `MAX_RETRIES_EXCEEDED` - Transient errors exceeded retry limit
- `DATABASE_ERROR` - Database operation failed
- `UNEXPECTED_ERROR` - Unclassified error
- Any other specific business reason code

## MDC Propagation Rules

**Important:** MDC values are **thread-local** and **NOT automatically inherited** by new threads.

✅ Works (same thread):
```java
ctx.markStageStart("STAGE_A");
log.info("In stage A");  // MDC values present
executeSyncOperation();  // MDC values present in called methods
```

❌ Does NOT work (new thread):
```java
ctx.markStageStart("STAGE_A");
new Thread(() -> {
    log.info("In new thread");  // MDC values are MISSING
}).start();
```

✅ Solution for async operations:
```java
// Save MDC context
Map<String, String> mdcContext = MDC.getCopyOfContextMap();

// Pass to async task
asyncTask(() -> {
    MDC.setContextMap(mdcContext);
    try {
        log.info("In async with MDC");
    } finally {
        MDC.clear();
    }
});
```

## Best Practices

1. **Always Cleanup MDC**
   ```java
   try {
       ctx.logSomething(log);
   } finally {
       ctx.cleanup();
   }
   ```

2. **Use Try-With-Resources Pattern (if implemented)**
   ```java
   try (TurnLoggingContext ctx = TurnLoggingContext.create(...)) {
       ctx.logTurnProcessingStart(log);
       // ...
       ctx.logTurnCompleted(log, ...);
   } // autoclosed/cleanup
   ```

3. **Don't Log Sensitive Data**
   ✅ `action="home"` 
   ❌ `content="user's private message"`

4. **Use Appropriate Log Levels**
   - Stage transitions: INFO
   - Intermediate steps: DEBUG
   - Retries: WARN
   - Failures: ERROR

5. **Include Latency in Completion Logs**
   ```java
   // Good: includes performance data
   ctx.logTurnCompleted(log, intent, action, confidence);
   
   // Or manually:
   log.info("Operation completed | duration_ms={} | result={}", 
       ctx.getTotalLatencyMs(), result);
   ```

6. **Correlate Related Operations**
   ```java
   // Pass correlation ID through service call chain
   ctx.logTurnRequested(log, correlationId, type);
   ```

## Testing Observability

### Unit Test Example

```java
@Test
void testTurnLoggingContext() {
    UUID turnId = UUID.randomUUID();
    UUID sessionId = UUID.randomUUID();
    UUID tenantId = UUID.randomUUID();
    
    TurnLoggingContext ctx = TurnLoggingContext.create(turnId, sessionId, tenantId);
    
    ctx.markStageStart("TEST_STAGE");
    Thread.sleep(10); // Simulate work
    
    long latency = ctx.getStageLatencyMs();
    assertTrue(latency >= 10, "Latency should be at least 10ms");
    
    ctx.cleanup();
    
    // Verify MDC was cleared
    assertNull(MDC.get("turnId"));
}
```

### Integration Test Example

```java
@Test
void testTurnLoggingInRequest() {
    mockMvc.perform(post("/v1/turns")
            .header("X-Correlation-ID", correlationId)
            .contentType(APPLICATION_JSON)
            .content(requestJson))
        .andExpect(status().isAccepted());
    
    // Verify logs contain expected fields
    // (Requires log capture in test setup)
    assertLogsContain("turnId", "sessionId", "tenantId");
}
```

## Troubleshooting

### "MDC values not appearing in logs"
- Verify your logback/log4j config includes `%X{turnId}` or similar in pattern
- Check MDC.put() was called before log statement
- Ensure cleanup() wasn't called prematurely

### "Missing tenant_id in logs"
- Verify TurnLoggingContext.create() was called with tenantId parameter
- Check session lookup succeeded (null tenantId defaults to random UUID)
- Inspect TurnResponse objects include tenantId field

### "Latency measurements seem wrong"
- Verify markStageStart() called before timing operation
- Check getStageLatencyMs() returns milliseconds (not seconds)
- Ensure no long sleeps between mark and measure

## Resources

- **Full Documentation:** `STRUCTURED_LOGGING_IMPLEMENTATION.md`
- **MDC Keys:** `LogConstants.java`
- **Utility Class:** `TurnLoggingContext.java`
- **Example Usage:** `TurnController.java`, `TurnProcessingWorker.java`

