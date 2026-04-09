# Speech-to-Text (STT) Abstraction Layer Audit Report

**Audit Date:** April 9, 2026  
**System:** VoixNova Core Platform - Voice Orchestration  
**Scope:** STT Provider Abstraction, Normalization, Error Handling, Observability

---

## Executive Summary

The STT abstraction layer demonstrates **strong architectural design** with provider-agnostic contracts, normalized transcripts, and conditional provider activation. However, the **SpeechToTextStage remains unimplemented**, and several critical concerns exist around observability, retry mechanisms, scalability limits, and security data handling.

---

## ✅ Passed Checks

### 1. **Provider Abstraction - Well Designed**
- ✅ **Interface Contract**: [SpeechToTextProvider.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/SpeechToTextProvider.java) defines a clean contract:
  - `getProviderName(): String` — unique provider identifier
  - `transcribe(String audioFilePath): Mono<TranscriptResult>` — reactive, provider-agnostic
- ✅ **Multiple Implementations**: Three providers implemented:
  - [StubSttProvider.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/providers/StubSttProvider.java) — for development/testing
  - [OpenAiWhisperSttProvider.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/providers/OpenAiWhisperSttProvider.java) — production-ready OpenAI Whisper
  - [GoogleCloudSttProvider.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/providers/GoogleCloudSttProvider.java) — production-ready Google Cloud STT

### 2. **Adapter Layer Validation - Excellent**
- ✅ **Provider-Specific Handling**: Each adapter isolates provider-specific logic:
  - **OpenAI**: Multipart form POST with Bearer token auth; parses text/duration/language from JSON
  - **Google**: Base64-encoded audio; JSON-based request with language/encoding config; confidence score extraction
  - **Stub**: Deterministic canned response for testing
- ✅ **Request/Response Normalization**: All provider responses converted to [TranscriptResult.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/dto/TranscriptResult.java) record with:
  ```java
  String transcriptText          // Canonical transcript
  double confidence              // Normalized 0.0-1.0
  String languageCode            // Standardized (e.g., "en-US")
  long durationMs                // Milliseconds
  String providerName            // Provider identifier
  ```
- ✅ **Conditional Activation**: Uses Spring `@ConditionalOnProperty`:
  - `vnova.stt.provider=stub` (default)
  - `vnova.stt.provider=openai` with `vnova.stt.openai.api-key`, `vnova.stt.openai.model`
  - `vnova.stt.provider=google` with `vnova.stt.google.api-key`, `vnova.stt.google.language-code`
- ✅ **No Core Logic Changes Required**: Switching providers requires only configuration changes; no code modifications.

### 3. **Transcript Normalization - Comprehensive**
- ✅ **Unified DTO**: [TranscriptResult.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/dto/TranscriptResult.java) ensures all outputs conform to the same schema.
- ✅ **Timestamp & Duration**: All providers extract and normalize duration in milliseconds.
- ✅ **Confidence Scoring**:
  - **OpenAI**: Defaults to 1.0 (no Whisper API confidence)
  - **Google**: Extracts from response; typically 0.0-1.0
  - **Stub**: Always 1.0
- ✅ **Language Code Standardization**: All normalized to BCP-47 format (e.g., "en-US").

### 4. **Error Handling - Structured**
- ✅ **Custom Exception**: [SttProviderException.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/exception/SttProviderException.java) captures:
  - Provider name
  - HTTP status code
  - Descriptive error message
  - Root cause (optional)
- ✅ **HTTP Status Handling**: Both OpenAI and Google adapters check for error status codes and emit [SttProviderException](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/exception/SttProviderException.java).
- ✅ **Reactive Error Propagation**: Errors wrapped in `Mono.error()` for proper reactive chain handling.
- ✅ **Timeout on Empty Results**: Google provider returns empty transcript record if no results returned (graceful degradation).

### 5. **Extensibility - Minimal Plug-and-Play Changes**
- ✅ **Simple Contract**: New provider only needs to implement [SpeechToTextProvider](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/SpeechToTextProvider.java).
- ✅ **Spring Integration**: Use `@Component` + `@ConditionalOnProperty` to register new provider automatically.
- ✅ **Configuration-Based Activation**: No wiring code changes required.
- ✅ **Example**: Adding Azure Speech Services would require:
  1. Create `AzureSpeechSttProvider implements SpeechToTextProvider`
  2. Add `@ConditionalOnProperty(name = "vnova.stt.provider", havingValue = "azure")`
  3. Update application config with `vnova.stt.provider=azure` + credentials
  4. No other code modifications needed.

### 6. **Reactive Architecture**
- ✅ **Non-Blocking I/O**: All implementations use Spring WebClient (reactive HTTP client).
- ✅ **Mono-based Returns**: Async transcription via `Mono<TranscriptResult>`, not blocking threads.
- ✅ **Pipeline Integration**: Fits seamlessly into [VoiceProcessingPipeline.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/VoiceProcessingPipeline.java).

---

## ❌ Failed Checks

### 1. **SpeechToTextStage Implementation - CRITICAL**
- ❌ **STATUS**: [SpeechToTextStage.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/stages/SpeechToTextStage.java) is a **placeholder**:
  ```java
  @Override
  public Mono<VoiceProcessingRequest> execute(VoiceProcessingRequest request) {
      // Placeholder for future implementation integrating STT Providers
      return Mono.just(request);
  }
  ```
- ⚠️ **Impact**: The stage passes requests through without transcription. No speech-to-text occurs in the actual pipeline.
- ⚠️ **Recommendation**: Implement to:
  1. Inject `SpeechToTextProvider` (Spring will auto-select based on config)
  2. Call `provider.transcribe(request.getAudioFilePath())`
  3. Store result in `VoiceProcessingRequest` (requires DTO update)
  4. Handle errors and log

### 2. **No Retry Mechanism - PRODUCTION RISK**
- ❌ **Retry Logic**: Neither OpenAI nor Google adapter implements retries for transient failures.
  - Network timeouts → fail immediately
  - Rate limit (429) → no backoff
  -Provider downtime → no fallback
- ❌ **Idempotency Keys**: No provider request deduplication (no `Idempotency-Key` header in OpenAI).
- ⚠️ **Recommendation**: Implement:
  - Exponential backoff with jitter (e.g., 100ms → 500ms → 2.5s)
  - Max 3 retries for transient errors (5xx, timeout, connection reset)
  - Circuit breaker pattern to fail-fast on sustained provider outages
  - Idempotency support to prevent duplicate transcriptions

### 3. **No Fallback Provider Chain - RESILIENCE GAP**
- ❌ **Single Provider**: System must pre-select one provider; if it fails, no fallback to another.
- ❌ **No Provider Ranking**: No "primary" + "secondary" STT strategy.
- ⚠️ **Recommendation**: Support fallback hierarchy:
  ```
  Primary: openai-whisper (if configured)
  Secondary: google-cloud-stt (if primary fails)
  Tertiary: stub (safe default)
  ```

### 4. **No Concurrent Request Limits - SCALABILITY CONCERN**
- ❌ **Unbounded Concurrency**: No semaphore/throttle on STT requests per session or globally.
  - All concurrent requests go directly to provider APIs
  - Provider rate limits may be exceeded (e.g., OpenAI: ~3,500 RPM free tier)
  - Cost/quota exhaustion risk
- ❌ **No Queue Management**: No backpressure handling if provider overloaded.
- ⚠️ **Recommendation**: Implement:
  - Per-provider request queue with max concurrency (e.g., 10 concurrent)
  - Rate limiter: tokens refilled periodically based on provider quota
  - Queue monitoring and alerting

### 5. **Incomplete Observability - LOGGING GAPS**
- ❌ **No MDC Context**: Adapter providers do NOT populate MDC with:
  - provider name
  - request ID / correlation ID
  - session ID
  - latency measurement
- ❌ **Missing Metrics**: No instrumentation for:
  - Latency distribution (p50, p95, p99)
  - Success/failure rate per provider
  - Request queue depth
  - Provider quota consumption
- ❌ **Minimal Logging**: Only basic info logs; no debug traces for request/response payloads (sanitized).
- ⚠️ **Recommendation**: Add:
  - MDC population in adapters
  - Micrometer metrics for each provider
  - Structured logs (JSON) with request metadata
  - Sanitized debug logging for troubleshooting

### 6. **Empty Audio Handling Inconsistent**
- ❌ **OpenAI**: Returns `Mono.error()` if file doesn't exist or not readable.
- ❌ **Google**: Encodes any file; API returns empty results if audio invalid.
- ❌ **Stub**: Returns canned transcript regardless of file state.
- ⚠️ **Recommendation**: Standardize:
  - Validate file exists/readable before provider call
  - Return empty `TranscriptResult("")` for silence, not errors
  - Reserve errors for provider/network faults

---

## ⚠️ Observations / Risks

### 1. **API Key Exposure Risk**
- **Risk**: API keys passed as constructor arguments; not validated to be non-null/blank.
  ```java
  private final String apiKey = "@Value(\"${vnova.stt.openai.api-key}\")"
  ```
- **Mitigation**: 
  - Use environment variables or secrets manager (Spring Cloud Config)
  - Add null/blank checks in constructors
  - Never log API keys (even in debug mode)
  - Consider credential rotation policy

### 2. **No Request/Response Size Limits**
- **Risk**: Large audio files (10+ MB per audio chunk from improved input handling) sent to providers without chunking:
  - OpenAI Whisper: 25 MB max file size (acceptable)
  - Google Speech: REST v1 limited to ~10 MB in single request (risk)
  - Both charge by duration/requests (cost explosion if large files accepted unchecked)
- **Mitigation**: 
  - Enforce max file size in VoiceInputService (currently 10 MB)
  - Implement provider-specific constraints
  - Document provider limitations

### 3. **Language Code Mismatch Risks**
- **Risk**: 
  - OpenAI returns language in ISO 639-1 (e.g., "en", "es")
  - Google expects BCP-47 (e.g., "en-US", "es-ES")
  - VoiceProcessingRequest normalizes to "en-US" (hardcoded in Google adapter)
- **Mitigation**: 
  - Make language code configurable per session
  - Document provider language format differences
  - Add conversion utilities

### 4. **No Audio Format Negotiation**
- **Risk**: 
  - OpenAI Whisper detects audio format automatically
  - Google Cloud requires explicit encoding config (LINEAR16, MP3, etc.)
  - System accepts .wav, .mp3, .m4a, .pcm but adapters may not handle all
- **Mitigation**: 
  - Pre-detect audio format (header validation already exists in VoiceInputService)
  - Pass format to provider-specific adapters
  - Validate compatibility before sending

### 5. **Confidence Score Semantics**
- **Risk**: 
  - OpenAI returns 1.0 (no real confidence)
  - Google returns 0.0-1.0 (real confidence)
  - Consumers may treat all 1.0 as "high confidence" (incorrect for Whisper)
- **Mitigation**: 
  - Document confidence score limitations per provider
  - Add `providerConfidenceNormalization` flag to TranscriptResult
  - Warn consumers about provider-specific semantics

### 6. **No Session-Level Transcript Tracking**
- **Risk**: Multiple transcripts for same session not cached or deduplicated.
  - Re-uploading same audio → duplicate STT calls → cost increase
  - No way to retrieve previous transcript for session
- **Mitigation**: 
  - Cache transcripts by audio file hash
  - Store in database with session/correlationId for retrieval
  - Add transcript cache TTL config

### 7. **Reactive Chain Error Handling**
- **Risk**: If `SpeechToTextStage` throws error, entire pipeline halts.
  - No fallback to transcription failure handling (e.g., "transcription_unavailable" flag)
  - Downstream stages (e.g., `TurnCreationStage`) expect transcript to be populated
- **Mitigation**: 
  - Make STT optional with `.onErrorResume()` (empty transcript if provider fails)
  - Add optional transcript field to turn entity
  - Log STT failures for observability

---

## 📊 Metrics & Performance

### Current State:

| Metric | Provider | Status | Value |
|--------|----------|--------|-------|
| **Latency (p50)** | OpenAI | ❓ | ~200-500ms (network dependent) |
| **Latency (p99)** | Google | ❓ | ~2-5s (REST v1 slower) |
| **Concurrent Limit** | All | ❌ | Unbounded (risky) |
| **Retry Attempts** | All | ❌ | 0 (immediate failure) |
| **Cache Hit Rate** | All | ❌ | 0% (no cache) |
| **Error Rate** | All | ⚠️ | Unknown (no metrics) |
| **Provider Quota** | OpenAI | ⚠️ | Depends on API tier |
| **Provider Quota** | Google | ⚠️ | Depends on API tier |

### Recommended Targets:
- **p50 Latency**: < 300ms (Whisper) / < 500ms (Google)
- **p99 Latency**: < 2s
- **Success Rate**: > 99% (with retries)
- **Error Rate**: < 0.1%
- **Cache Hit Rate**: > 50% (if caching enabled)

---

## 🔧 Recommendations for Improvement

### Priority 1 (Critical - Must Fix)

1. **✋ Implement SpeechToTextStage**
   - Inject `SpeechToTextProvider` as dependency
   - Call `transcribe(audioFilePath)` on request audio
   - Update `VoiceProcessingRequest` DTO to carry `TranscriptResult`
   - Handle `SttProviderException` with `.onErrorResume()` for graceful failure

2. **🔄 Add Retry with Exponential Backoff**
   - Use Spring Retry (`@Retryable`) or Reactor `retry()` with backoff
   - Configure per provider (3 retries, 100ms initial delay, 2x multiplier)
   - Log retry attempts and failures

3. **📡 Implement Rate Limiting per Provider**
   - Use Semaphore or RateLimiter (Bucket4j or Guava)
   - Config: `vnova.stt.openai.concurrency=10`, `vnova.stt.google.concurrency=5`
   - Queue waiting requests; reject if queue full (backpressure)

### Priority 2 (High - Strongly Recommended)

4. **📊 Add Observability (Metrics & Logging)**
   - Populate MDC: provider name, session ID, correlation ID
   - Micrometer counters: `stt.requests`, `stt.success`, `stt.failures` (tagged by provider)
   - Timer: `stt.latency` (p50, p95, p99 per provider)
   - Structured logs with request metadata (sanitized transcripts)

5. **🛡️ Add Fallback Provider Chain**
   - Config property: `vnova.stt.providers.priority=["openai", "google", "stub"]`
   - If primary fails, try secondary; if both fail, use stub
   - Log fallback events

6. **🔒 Secure API Key Handling**
   - Move to Spring Cloud Config or AWS SecretsManager
   - Add validation (non-null, non-blank, matches expected format)
   - Rotate keys on schedule; never log keys

### Priority 3 (Medium - Nice to Have)

7. **💾 Implement Transcript Caching**
   - Cache key: SHA256(audio file binary)
   - TTL: configurable (default 24h)
   - Store with session ID, timestamp, provider name
   - Database: add `transcript_cache` table

8. **🎯 Add Audio Format Detection**
   - Extend header validation to populate format flag
   - Pass format to adapters; validate provider support
   - Reject unsupported formats early

9. **📈 Provider Quota Monitoring**
   - Track cumulative requests per provider per day
   - Alert if quota consumption > 80%
   - Config: `vnova.stt.quota.daily.openai=100000`

10. **🧪 Add Integration Tests**
    - Mock OpenAI and Google APIs using WireMock
    - Test happy path, error scenarios, timeout handling
    - Test fallback chain behavior
    - Verify transcript normalization across providers

---

## Implementation Checklist

- [ ] Implement `SpeechToTextStage.execute()` with provider injection
- [ ] Update `VoiceProcessingRequest` to carry transcript result
- [ ] Add retry logic with exponential backoff (Priority 1)
- [ ] Implement rate limiter and queue for concurrent requests (Priority 1)
- [ ] Add MDC context and Micrometer metrics (Priority 2)
- [ ] Implement fallback provider chain (Priority 2)
- [ ] Secure API key handling in configuration (Priority 2)
- [ ] Add transcript caching layer (Priority 3)
- [ ] Extend audio format detection (Priority 3)
- [ ] Add quota monitoring and alerting (Priority 3)
- [ ] Write integration tests (Priority 3)

---

## Conclusion

The STT abstraction layer is **architecturally sound** with excellent provider isolation and normalization. However, it remains **incomplete** (placeholder stage) and lacks critical production features (retry, fallback, rate limiting, observability). Implementing Priority 1 recommendations will move the system to a **minimum viable production state**. Priority 2 & 3 recommendations will enhance **reliability, observability, and cost management**.

**Target Completion**: Priority 1 items within 1 sprint; Priority 2 within 2 sprints; Priority 3 as technical debt.
