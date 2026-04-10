# Text-to-Speech (TTS) Abstraction Layer Audit Report

**Audit Date:** April 9, 2026  
**System:** VoixNova Core Platform - Voice Orchestration  
**Scope:** TTS Provider Abstraction, Audio Output Generation, Error Handling, Observability

---

## Executive Summary

The TTS abstraction layer **exists architecturally** but is **essentially non-functional**:
- ✅ Provider interface is well-designed (`TextToSpeechProvider`)
- ✅ Output handling infrastructure exists (streaming, persistence)
- ❌ **NO providers implemented** — interface has no implementations
- ❌ **NO pipeline stage** — no `TextToSpeechStage` to trigger synthesis
- ❌ **NO synthesis logic** — response audio never generated from text
- ❌ **CRITICAL**: System accepts text responses but cannot convert them to speech

The layer is **production-incomplete** and requires **immediate implementation** to enable voice output capabilities.

---

## ✅ Passed Checks

### 1. **Provider Interface Design - Excellent**
- ✅ **Clean Contract**: [TextToSpeechProvider.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/TextToSpeechProvider.java)
  ```java
  public interface TextToSpeechProvider {
      Mono<String> synthesize(String text);
  }
  ```
  - Simple, reactive, provider-agnostic
  - Returns file path to generated audio
  - Well-documented javadoc

### 2. **Output Serving Infrastructure - Functional**
- ✅ **VoiceOutputService**: [VoiceOutputService.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/service/VoiceOutputService.java)
  - Safely fetches audio from persistent storage
  - Validates file existence before streaming
  - Graceful error handling (AudioNotReadyException)
  - Logs audio metadata (format, size)

- ✅ **VoiceOutputController**: [VoiceOutputController.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/controller/VoiceOutputController.java)
  - REST endpoint: `GET /v1/voice/output/{turnId}`
  - Proper streaming response (Content-Type: audio/mpeg or audio/wav)
  - Content-Disposition header for client handling
  - Reactive (non-blocking) response

### 3. **Data Model - Supports TTS**
- ✅ **TurnEntity**: [TurnEntity.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/entity/TurnEntity.java)
  - `responseText` field — persists AI-generated text
  - `responseAudioPath` field — persists audio path after synthesis
  - `responseGeneratedAt` — tracks generation timestamp

- ✅ **Exception Handling**: [AudioNotReadyException](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/exception/AudioNotReadyException.java)
  - Proper HTTP 202 ACCEPTED response during processing
  - Non-blocking poll mechanism

### 4. **Extensibility Pattern - Well-Structured**
- ✅ Similar to STT layer design
- ✅ Spring configuration-based provider selection (`@ConditionalOnProperty`)
- ✅ Easy to add providers: Google, Azure, Amazon Polly, ElevenLabs, etc.

---

## ❌ Failed Checks

### 1. **NO TTS Provider Implementations - CRITICAL**
- ❌ **STATUS**: Zero providers implemented
  - No Google Cloud Text-to-Speech
  - No Azure Cognitive Services
  - No Amazon Polly
  - No ElevenLabs
  - No open-source alternatives (Festival, eSpeak, etc.)
- ⚠️ **Impact**: Interface exists but is **unusable**. System cannot synthesize any speech.

### 2. **NO TextToSpeechStage Pipeline Component - CRITICAL**
- ❌ **STATUS**: No stage to trigger TTS processing
  - Pipeline only has: AudioValidationStage → SpeechToTextStage → TurnCreationStage
  - No downstream stage to call `textToSpeechProvider.synthesize(responseText)`
  - Response audio path remains NULL in database
  - Users cannot retrieve audio output
- ⚠️ **Impact**: Complete feature gap — text responses generated but never converted to audio.

### 3. **Response Audio Never Generated - SYSTEM FLAW**
- ❌ **Flow Broken**:
  1. User input (voice) → STT → transcript ✅
  2. AI processing → response text ✅
  3. TTS synthesis → **MISSING** ❌
  4. Audio streaming → endpoint exists but path is NULL
- ⚠️ **Impact**: `GET /v1/voice/output/{turnId}` always returns HTTP 202 (AudioNotReadyException)

### 4. **No Voice Generation Configuration - MISSING**
- ❌ No application properties for TTS:
  - `vnova.tts.provider` (stub, google, azure, polly, elevenlabs)
  - `vnova.tts.google.api-key`
  - `vnova.tts.voice-name` (e.g., "en-US-Neural2-A")
  - `vnova.tts.sample-rate` (8000, 16000, 22050, 44100)
  - `vnova.tts.audio-format` (MP3, WAV, LINEAR16, OGG_OPUS)

### 5. **No Audio Output Validation - OUTPUT QUALITY GAP**
- ❌ No normalization of audio output:
  - Different providers return different formats (MP3, WAV, OGG, etc.)
  - Different sample rates (8kHz, 16kHz, 22.05kHz, 44.1kHz, 48kHz)
  - Different bitrates and quality
  - No conversion pipeline to standardize
- ❌ No quality metrics:
  - No naturalness evaluation
  - No voice clarity validation
  - No pronunciation accuracy checks
  - No latency monitoring

### 6. **No Error Handling for TTS Failures - RESILIENCE GAP**
- ❌ If synthesis fails:
  - No retry mechanism
  - No fallback provider chain (e.g., Google → Polly → stub)
  - No timeout handling
  - No quota/rate limit management
- ❌ Turn entity persisted without audio path; users blocked indefinitely

### 7. **No Observability for Audio Generation - LOGGING GAPS**
- ❌ Missing MDC context:
  - No provider name tracking
  - No text-to-speech latency measurement
  - No audio file size/format logging
- ❌ No metrics:
  - Synthesis time (p50, p95, p99)
  - Success/failure rate per provider
  - Audio generation queue depth
- ❌ No security:
  - Sensitive text not redacted in logs
  - No data scrubbing before provider transmission

### 8. **No Concurrent Request Management - SCALABILITY RISK**
- ❌ No rate limiting or backpressure:
  - Unbounded TTS requests to providers
  - Risk of quota exhaustion
  - Cost explosion (e.g., Google TTS: ~$4 per 1M chars)
  - No queue or request batching

### 9. **No Voice/Language Configuration - FUNCTIONALITY GAP**
- ❌ No per-session voice selection:
  - All users get same voice (if TTS existed)
  - No support for gender/accent preferences
  - No multi-language support framework
- ❌ No audio format negotiation:
  - No way to specify MP3 vs WAV
  - No sample rate selection (mobile vs desktop)
  - No bitrate optimization

### 10. **No Integration with AI Response Pipeline - ARCHITECTURAL GAP**
- ❌ TurnService generates response text but doesn't trigger TTS
- ❌ No async job to synthesize text → audio
- ❌ No mechanism to link audio path back to turn after generation
- ❌ Streaming response blocks on audio availability (HTTP 202 retry loop)

---

## ⚠️ Observations / Risks

### 1. **Blocking Output Streaming**
- **Risk**: Clients must poll `GET /v1/voice/output/{turnId}` repeatedly
  - Returns 202 ACCEPTED until audio is ready
  - No long-polling or WebSocket alternative
  - WireShark shows repeated 202s: inefficient
- **Mitigation**: Implement async audio generation + server-sent events or WebSocket for notification

### 2. **User Experience Gap**
- **Risk**: Voice assistants are expected to speak (not silent!)
  - Current: Text response only
  - Expected: Voice response + text fallback
  - Users may think system is broken
- **Mitigation**: Implement TTS immediately; treat as critical feature

### 3. **Cost Uncontrolled**
- **Risk**: Once TTS is implemented without rate limits:
  - Google TTS: $4 per 1M characters
  - Amazon Polly: $15 per 1M characters
  - Malicious users can trigger synthesis of billions of chars
  - No quota per session/day/user
- **Mitigation**: Pre-implement rate limiting (e.g., max 100K chars/session/day)

### 4. **Audio Format Fragmentation**
- **Risk**: Different client devices need different formats:
  - Mobile: MP3 (lower bandwidth)
  - Web: MP3 or WAV
  - IoT: Linear PCM or Opus
- **Mitigation**: Generate multiple formats or transcode on-demand

### 5. **Voice Quality Inconsistency**
- **Risk**: If/when multiple providers added:
  - Google = premium natural voices
  - Amazon Polly = lower cost, less natural
  - Open-source = variable quality
  - Users notice inconsistent voice experience
- **Mitigation**: Document per-provider voice quality; allow user selection

### 6. **Latency Expectations**
- **Risk**: Users expect near-instant response
  - TTS latency: 500ms - 5s depending on provider
  - Network + encoding adds more delays
  - Sum might be 5-10s total roundtrip
- **Mitigation**: Implement streaming synthesis (output audio chunks as they generate)

### 7. **Sensitive Text Exposure**
- **Risk**: User personal data sent to external TTS providers
  - Names, addresses, credit card info read aloud
  - Providers store audio logs (privacy risk)
  - No explicit consent mechanism
- **Mitigation**: Add user consent UI; consider on-premise TTS for sensitive data

### 8. **No Fallback for Provider Outage**
- **Risk**: If primary provider fails (maintenance, regional outage):
  - All TTS requests fail
  - Users get errors
  - No automatic failover to secondary provider
- **Mitigation**: Implement provider fallback chain (primary → secondary → stub)

---

## 📊 Metrics & Performance

### Current State:

| Metric | Target | Current | Status |
|--------|--------|---------|--------|
| **Providers Implemented** | ≥1 | 0 | ❌ |
| **Pipeline Stage** | YES | NO | ❌ |
| **Audio Generation** | YES | NO | ❌ |
| **Output Formats** | ≥2 (MP3, WAV) | TBD | ❌ |
| **Supported Languages** | ≥5 | TBD | ❌ |
| **p50 Latency** | < 500ms | N/A | ❌ |
| **p99 Latency** | < 3s | N/A | ❌ |
| **Success Rate** | > 99% | 0% (no impl) | ❌ |
| **Concurrent Limit** | TBD | ∞ (unlimited) | ⚠️ |
| **Error Rate** | < 0.1% | Unknown | ❌ |
| **Cost/1K chars** | < $0.01 | N/A | ❌ |

### When Implemented (Estimated):
- **p50 Latency**: 300-800ms (provider dependent: Google < Amazon < stub)
- **p99 Latency**: 1.5-5s
- **Success Rate**: 98-99% (with retries)
- **Cost**: $0.001-0.015 per request (varies by provider & text length)

---

## 🔧 Recommendations for Improvement

### Priority 1 (Critical - Blocking Feature)

1. **✅ Implement TTS Provider Interface**
   - [ ] Create `GoogleCloudTtsProvider implements TextToSpeechProvider`
   - [ ] Create `StubTtsProvider` for local testing (generates silence or beep)
   - [ ] Use `@ConditionalOnProperty` for activation
   - [ ] Call provider to synthesize text → audio file

2. **✅ Create TextToSpeechStage Pipeline Component**
   - [ ] Add to `VoiceProcessingPipeline` after TurnCreationStage
   - [ ] Inject `TextToSpeechProvider` dependency
   - [ ] Call `provider.synthesize(request.getTranscript().transcriptText())`
   - [ ] Update `TurnEntity.responseAudioPath` with generated file path
   - [ ] Handle errors gracefully (empty path if TTS fails)

3. **✅ Add Configuration Properties**
   - [ ] `vnova.tts.provider=stub|google|polly|azure|elevenlabs`
   - [ ] `vnova.tts.google.api-key` (if using Google)
   - [ ] `vnova.tts.voice-name` (e.g., "en-US-Neural2-A")
   - [ ] `vnova.tts.sample-rate=16000`
   - [ ] `vnova.tts.audio-format=mp3`

4. **✅ Audio Output Normalization**
   - [ ] Generate in standardized format (MP3 @ 128kbps, 16kHz recommended)
   - [ ] Store audio files in `/tmp/voice-outputs/{turnId}_{timestamp}.mp3`
   - [ ] Validate audio file before persisting path

### Priority 2 (High - Production Ready)

5. **📡 Add Rate Limiting & Quota Management**
   - [ ] Semaphore: max 10 concurrent TTS requests
   - [ ] Per-session quota: max 100K chars/day
   - [ ] Per-provider quota tracking
   - [ ] Reject excess requests gracefully

6. **🔄 Implement Retry & Fallback**
   - [ ] Exponential backoff for transient failures (3 retries)
   - [ ] Fallback provider chain: google → polly → stub
   - [ ] Timeout: 10s max per request
   - [ ] Circuit breaker on sustained provider outage

7. **📊 Add Observability (Metrics & Logging)**
   - [ ] MDC: provider name, text length, correlationId
   - [ ] Micrometer timers: `tts.latency` per provider
   - [ ] Counters: `tts.requests`, `tts.success`, `tts.failures`
   - [ ] Structured logs: text snippet (first 50 chars, sanitized)
   - [ ] Audio metadata logs: format, sample rate, size, duration

8. **🛡️ Security & Consent**
   - [ ] Add `tts_consent_given` flag to TurnEntity
   - [ ] Sanitize sensitive patterns (SSN, CC numbers) before sending to provider
   - [ ] Log redaction policy for PII in transcripts
   - [ ] Document provider data retention policies

### Priority 3 (Medium - Nice to Have)

9. **🎯 Multi-Format Audio Output**
   - [ ] Support MP3, WAV, OGG Opus
   - [ ] Allow client to request format in output endpoint
   - [ ] Transcode on-demand or cache multiple formats

10. **🗣️ Voice & Language Support**
    - [ ] Per-session voice preference (gender, accent)
    - [ ] Multi-language support (auto-detect or explicit)
    - [ ] Voice sampling library (let users preview)

11. **💾 Audio Caching**
    - [ ] Cache by hash of text + voice + language
    - [ ] TTL: 30 days
    - [ ] Reduces cost for repeated responses

12. **🧪 Add Integration Tests**
    - [ ] Mock Google/Polly APIs using WireMock
    - [ ] Test happy path, timeout, error scenarios
    - [ ] Test fallback chain behavior
    - [ ] Verify audio file generation and cleanup

13. **🚀 Streaming/Progressive Audio**
    - [ ] Stream audio chunks as they're generated
    - [ ] Reduce end-to-end latency for long responses
    - [ ] Better UX (users hear audio sooner)

---

## Implementation Checklist

### Phase 1: MVP (Week 1)
- [ ] Implement `StubTtsProvider` (generates silence)
- [ ] Implement `TextToSpeechStage`
- [ ] Add `vnova.tts.provider` configuration
- [ ] Add `responseAudioPath` population in turn
- [ ] Test end-to-end: Turn → response text → audio path

### Phase 2: Production (Week 2)
- [ ] Implement `GoogleCloudTtsProvider`
- [ ] Add rate limiting (semaphore)
- [ ] Add MDC logging and metrics
- [ ] Add retry logic
- [ ] Document Google Cloud setup

### Phase 3: Polish (Week 3)
- [ ] Implement fallback chain
- [ ] Add security/consent handling
- [ ] Add multi-format support
- [ ] Performance optimization
- [ ] User testing

---

## Comparison: STT vs TTS Status

| Component | STT | TTS |
|-----------|-----|-----|
| Interface | ✅ Defined | ✅ Defined |
| Implementations | ✅ 3 (Stub, Google, OpenAI) | ❌ 0 |
| Pipeline Stage | ✅ Implemented | ❌ Missing |
| Configuration | ✅ Applied | ❌ Not setup |
| Error Handling | ✅ Structured | ❌ Unknown |
| Observability | ⚠️ Partial | ❌ None |
| Rate Limiting | ❌ No | ❌ No |
| Retry Logic | ❌ No | ❌ No |
| Production Ready | ⚠️ Partial | ❌ No |

---

## Conclusion

The TTS abstraction layer is **architecturally well-designed** but **completely unimplemented**. It is currently **non-functional** and **blocking the voice output feature**.

**Immediate Actions Required**:
1. Implement TextToSpeechStage (TODAY)
2. Add Google Cloud TTS provider (THIS WEEK)
3. Add rate limiting and retry logic (NEXT WEEK)
4. Enable production traffic (AFTER TESTING)

**Without these changes**:
- ❌ Voice outputs are silent
- ❌ Users cannot hear responses
- ❌ Feature is incomplete
- ❌ Product expectations unmet

**Estimated Effort**: 
- MVP (stub provider): 2-4 hours
- Google Cloud provider: 4-6 hours
- Rate limiting & retries: 4-6 hours
- Testing & deployment: 4-8 hours
- **Total: 1-2 weeks for full production readiness**

---

## Files Involved

### Core Files
- [TextToSpeechProvider.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/TextToSpeechProvider.java) — interface (defined but unused)
- [VoiceOutputService.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/service/VoiceOutputService.java) — audio streaming (functional)
- [VoiceOutputController.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/controller/VoiceOutputController.java) — REST endpoint (functional)
- [TurnEntity.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/entity/TurnEntity.java) — persistence (supports TTS)
- [TurnService.java](backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/service/TurnService.java) — orchestration (no TTS)

### To Create
- `GoogleCloudTtsProvider.java` — implementation
- `StubTtsProvider.java` — test stub
- `TextToSpeechStage.java` — pipeline stage
- `TtsConfiguration.java` — config properties
- Test classes & mocks
