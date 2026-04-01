# Execution Recording & Replay Feature

## Overview

The **Execution Recording & Replay** feature enables comprehensive tracking and debugging of AI execution flows by recording each step of an execution and providing the ability to replay and analyze execution context.

This feature is essential for:
- **Debugging** failed executions with step-by-step context
- **Audit trails** for compliance and transparency
- **Replay analysis** to understand what happened during execution
- **Performance insights** into execution timing and step dependencies
- **Error diagnosis** with complete step-level error information

## Architecture

### Components

#### 1. **ExecutionTraceEntity**
R2DBC entity that represents an aggregated execution trace:
```java
- id: UUID (primary key)
- executionId: String (unique identifier for the execution)
- sessionId: String (tie to user session)
- tenantId: UUID (multi-tenant isolation)
- userId: UUID (track who executed)
- totalSteps: Integer (final step count)
- completedSteps: Integer (successfully completed steps)
- failedSteps: Integer (failed steps count)
- status: String (RECORDING, COMPLETED, REPLAYED)
- startedAt: Instant (execution start time)
- completedAt: Instant (execution end time)
- replayedAt: Instant (last replay timestamp)
```

Status Values:
- `RECORDING`: Trace is currently being recorded
- `COMPLETED`: Recording finished, all steps recorded
- `REPLAYED`: Execution has been replayed for debugging/analysis

#### 2. **ExecutionRecorder Service**
Manages the lifecycle of execution recording:

```java
// Start recording a new execution
Mono<ExecutionTraceEntity> startRecording(
    String executionId,
    String sessionId,
    UUID tenantId,
    UUID userId
)

// Record individual execution steps
void recordStep(
    String executionId,
    String sessionId,
    String agentId,
    int stepNumber,
    String stepName,
    String status,        // SUCCESS or FAILED
    String inputPayload,  // JSON
    String outputPayload, // JSON or null
    String errorMessage   // null for success
)

// Mark execution as completed
Mono<ExecutionTraceEntity> completeRecording(
    String executionId,
    int totalSteps,
    int completedSteps,
    int failedSteps
)

// Mark execution as replayed
Mono<ExecutionTraceEntity> markAsReplayed(String executionId)
```

#### 3. **ExecutionContext Model**
In-memory representation of reconstructed execution state:

```java
public class ExecutionContext {
    String executionId;
    String sessionId;
    Map<String, Object> variables;      // All execution variables
    Map<String, Object> stepResults;    // Results from each step
    int currentStepNumber;              // Last processed step
    String lastErrorMessage;            // Last error, if any
}
```

#### 4. **ExecutionReplay Service**
Reconstructs and replays execution from recorded steps:

```java
// Reconstruct full execution context
ExecutionContext reconstructExecutionContext(ExecutionTraceEntity trace)

// Replay an execution and mark it as replayed
Mono<ExecutionContext> replayExecution(ExecutionTraceEntity trace)

// Get execution context at specific step (point-in-time debugging)
ExecutionContext getContextAtStep(ExecutionTraceEntity trace, int stepNumber)

// Retrieve all recorded steps in order
List<ExecutionStepLog> getExecutionSteps(String executionId)
```

#### 5. **ExecutionDebugger Service**
Provides analysis and debugging operations:

```java
// Open execution for debugging
Mono<ExecutionTraceEntity> openForDebug(String executionId)

// Get step-by-step sequence
List<ExecutionStepLog> getStepSequence(String executionId)

// Analyze failure points
List<ExecutionStepLog> analyzeFailures(String executionId)

// Get context at specific step
ExecutionContext inspectAtStep(ExecutionTraceEntity trace, int stepNumber)

// Get human-readable debug summary
String getDebugSummary(ExecutionTraceEntity trace)
```

## Integration with LLM Service

The execution recording is transparently integrated into `DefaultLLMService`. When an LLM call is made:

1. **LLM Request** is serialized to JSON
2. **LLM Response** is serialized to JSON
3. **Step Status** (SUCCESS/FAILED) is recorded
4. **Error Messages** are captured for failed calls
5. **Timing Information** is included in the response

### Recording Points

```java
DefaultLLMService.generate(LLMRequest) {
    // ... call adapter ...
    recordLLMExecution(request, response, "SUCCESS", null);
}

DefaultLLMService.generateAsync(LLMRequest) {
    // ... async call ...
    recordLLMExecution(request, response, "SUCCESS", null);
}

DefaultLLMService.recordLLMExecution() {
    // Serialize to ExecutionStepLog via ExecutionRecorder
}
```

## Database Schema

### execution_traces Table

```sql
CREATE TABLE execution_traces (
    id              UUID PRIMARY KEY,
    execution_id    VARCHAR(255) UNIQUE NOT NULL,
    session_id      VARCHAR(255) NOT NULL,
    tenant_id       UUID NOT NULL,          -- multi-tenant
    user_id         UUID NOT NULL,          -- audit trail
    total_steps     INTEGER DEFAULT 0,
    completed_steps INTEGER DEFAULT 0,
    failed_steps    INTEGER DEFAULT 0,
    status          VARCHAR(32) NOT NULL,   -- RECORDING, COMPLETED, REPLAYED
    started_at      TIMESTAMPTZ NOT NULL,
    completed_at    TIMESTAMPTZ,
    replayed_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL
);

-- Indexes for efficient querying
CREATE INDEX idx_execution_traces_execution_id ON execution_traces (execution_id);
CREATE INDEX idx_execution_traces_session_id   ON execution_traces (session_id);
CREATE INDEX idx_execution_traces_tenant_user  ON execution_traces (tenant_id, user_id);
CREATE INDEX idx_execution_traces_status       ON execution_traces (status);
```

The table leverages existing `execution_step_logs` table for individual step details.

## Usage Examples

### Example 1: Recording an Execution Flow

```java
@Service
public class OrderProcessingService {
    
    @Autowired
    private ExecutionRecorder recorder;
    
    public void processOrder(Order order, String sessionId) {
        String executionId = "order_" + order.getId();
        UUID tenantId = order.getTenantId();
        UUID userId = order.getUserId();
        
        // Start recording
        ExecutionTraceEntity trace = recorder
            .startRecording(executionId, sessionId, tenantId, userId)
            .block();
        
        try {
            // Step 1: Validate order
            recorder.recordStep(executionId, sessionId, "ORDER_AGENT", 1,
                "VALIDATE_ORDER", "SUCCESS",
                objectMapper.writeValueAsString(order), 
                "{\"valid\": true}", null);
            
            // Step 2: Process payment
            recorder.recordStep(executionId, sessionId, "ORDER_AGENT", 2,
                "PROCESS_PAYMENT", "SUCCESS",
                "{\"amount\": " + order.getTotal() + "}", 
                "{\"transactionId\": \"TX123\"}", null);
            
            // Step 3: Update inventory
            recorder.recordStep(executionId, sessionId, "ORDER_AGENT", 3,
                "UPDATE_INVENTORY", "SUCCESS",
                objectMapper.writeValueAsString(order.getItems()), 
                "{\"updated\": true}", null);
            
            // Mark complete
            recorder.completeRecording(executionId, 3, 3, 0).block();
            
        } catch (Exception e) {
            recorder.recordStep(executionId, sessionId, "ORDER_AGENT", 
                getCurrentStep(), "FAILED", "FAILED", null, null, e.getMessage());
            throw e;
        }
    }
}
```

### Example 2: Debugging a Failed Execution

```java
@RestController
@RequestMapping("/api/debug/executions")
public class ExecutionDebugController {
    
    @Autowired
    private ExecutionDebugger debugger;
    
    @GetMapping("/{executionId}")
    public String debugExecution(@PathVariable String executionId) {
        ExecutionTraceEntity trace = debugger.openForDebug(executionId).block();
        
        // Get human-readable summary
        String summary = debugger.getDebugSummary(trace);
        return summary;
    }
    
    @GetMapping("/{executionId}/failures")
    public List<ExecutionStepLog> getFailures(@PathVariable String executionId) {
        return debugger.analyzeFailures(executionId);
    }
    
    @GetMapping("/{executionId}/steps")
    public List<ExecutionStepLog> getSteps(@PathVariable String executionId) {
        return debugger.getStepSequence(executionId);
    }
}
```

### Example 3: Replaying for Analysis

```java
@Service
public class ExecutionAnalysisService {
    
    @Autowired
    private ExecutionReplay replay;
    
    public void analyzeExecution(String executionId) {
        ExecutionTraceEntity trace = /* fetch trace */;
        
        // Replay to reconstruct context
        ExecutionContext context = replay.replayExecution(trace).block();
        
        // Access all variables at any point
        Object stepResult = context.getStepResult(2, "PROCESS_PAYMENT");
        
        // Analyze complete execution flow
        context.getStepResults().forEach((stepKey, result) -> {
            log.info("Step: {} -> {}", stepKey, result);
        });
    }
}
```

## Features

### Multi-Tenant Support
- Traces are isolated by `tenant_id`
- Queries respect tenant boundaries
- User-level audit trails with `user_id`

### High-Performance Queries
- Indexed on execution_id, session_id, tenant_id, status
- Efficient point-in-time reconstruction via `getContextAtStep()`
- Non-blocking reactive API (Mono/Flux) for async operations

### Automatic Error Tracking
- Error messages captured at step level
- Error message available in debug summary
- Failed step count aggregated in trace statistics

### Flexible Payload Storage
- Input and output payloads stored as JSON
- Automatic serialization via ObjectMapper
- Handles null payloads gracefully

## Best Practices

1. **Always Complete Traces**: Call `completeRecording()` to finalize step counts and timing
2. **Serialize Payloads**: Use ObjectMapper to convert request/response to JSON
3. **Meaningful Step Names**: Use descriptive names like "ORDER_VALIDATION", "PAYMENT_PROCESSING"
4. **Error Context**: Include error details in errorMessage for efficient diagnosis
5. **Async Support**: Use Mono/Flux for non-blocking recording in high-load scenarios
6. **TTL Management**: Consider archiving old traces based on compliance requirements

## Performance Considerations

- **Recording Overhead**: ~1-2ms per step (database write)
- **Replay Performance**: O(n) where n = number of steps (typically small)
- **Storage**: ~500 bytes per step + payload size (varies by data complexity)
- **Indexes**: All common queries have index support for sub-second responses

## Limitations

- Step reconstruction is deterministic within a session
- Async execution timing may not reflect production timings
- Payload sizes over 1MB may impact performance (use references instead)
- Global queries (cross-tenant) require admin privileges

## Future Enhancements

- [ ] Automatic trace archival and purging based on TTL
- [ ] Distributed tracing via OpenTelemetry integration
- [ ] Step-level metrics and SLI tracking
- [ ] ML-based anomaly detection in execution patterns
- [ ] Replay with custom variable substitution
- [ ] Visual execution flow diagram generation
