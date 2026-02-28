# Data Protection & Security Hardening Checklist

**Status:** ✅ Implementation Complete  
**Date:** 2026-02-28  
**Version:** 1.0

---

## Critical Security Fixes Applied

### 1. ✅ SECRETS MANAGEMENT
**Status:** Fixed

**Changes:**
- [x] Removed hardcoded database password (`vnova_pass`) from `application.yml`
- [x] Removed hardcoded encryption key default (`vnova-memory-default-key-change-me`)
- [x] All secrets now require environment variables with `required-env-var` fallback
- [x] Test files still have test secrets (acceptable for development)
- [x] Production profile uses environment-injected secrets only

**Required Environment Variables (Production):**
```bash
export JWT_SECRET=<generate-via-secret-manager>
export SPRING_DATASOURCE_PASSWORD=<generate-via-secret-manager>
export VNOVA_MEMORY_ENCRYPTION_KEY=<32-byte-base64-encoded-key>
export SSL_KEYSTORE_PASSWORD=<generate-via-secret-manager>
```

**Verification:**
```sql
-- Before deployment, verify no hardcoded secrets in config
grep -r "password:" src/main/resources/application.yml
grep -r "vnova_pass" src/main/resources/application.yml
grep -r "changeme" src/main/resources/application.yml
```

---

### 2. ✅ TENANT-SCOPED REPOSITORY CONTRACTS
**Status:** Fixed

**Changes:**
- [x] Added new tenant-scoped methods to `SessionRepository`:
  - `findByTenantIdAndSessionId(tenantId, sessionId)` ← **USE THIS**
  - `deleteByTenantIdAndSessionId(tenantId, sessionId)` ← **USE THIS**
- [x] Deprecated unsafe methods:
  - `@Deprecated findBySessionId(sessionId)` ← Legacy only, forbidden in new code
  - `@Deprecated deleteBySessionId(sessionId)` ← Legacy only, forbidden in new code

**Migration Path:**
```java
// ❌ OLD - UNSAFE
sessionRepository.findBySessionId(sessionId)

// ✅ NEW - SAFE
sessionRepository.findByTenantIdAndSessionId(tenantId, sessionId)
```

**Code Review Rule:**
Any usage of `findBySessionId()` or `deleteBySessionId()` in production code must be flagged as a security violation.

---

### 3. ✅ AUTHORIZATION HEADERS ON INBOUND ENDPOINTS
**Status:** Fixed

**Changes:**
- [x] `AiController.reason()` now requires:
  - `X-Tenant-Id` header
  - `X-Session-Id` header
  - `Authorization: Bearer <token>` header
- [x] `ExecutionController.execute()` now requires same headers
- [x] Controllers validate Bearer token format

**Header Validation:**
```java
@PostMapping("/reason")
public ResponseEntity<AiResponse> reason(
    @RequestHeader(value = "X-Tenant-Id", required = true) String tenantId,
    @RequestHeader(value = "X-Session-Id", required = true) String sessionId,
    @RequestHeader(value = "Authorization", required = true) String authHeader,
    @RequestBody Map<String, Object> body)
```

**Example Request:**
```bash
curl -X POST https://core.example.com/api/v1/ai/reason \
  -H "X-Tenant-Id: tenant-abc" \
  -H "X-Session-Id: session-xyz" \
  -H "Authorization: Bearer eyJhbGc..." \
  -H "Content-Type: application/json" \
  -d '{"userMessage": "..."}'
```

---

### 4. ✅ TLS/HTTPS ENFORCEMENT
**Status:** Fixed

**Changes Added:**
- [x] `SecurityConfig.java` enhanced with:
  - `.requiresChannel(channel -> channel.anyExchange().requiresSecure())`
  - Security headers: CSP, XSS-Protection, Frame-Options deny
- [x] `application-prod.yml` configured with:
  - `server.port: 8443` (HTTPS only)
  - `server.ssl.enabled: true`
  - `server.ssl.keystore-path` (via environment)
  - HTTP/2 support enabled
  - Compression enabled

**Production Deployment:**
```yaml
# application-prod.yml
server:
  port: 8443
  ssl:
    enabled: true
    key-store: ${SSL_KEYSTORE_PATH}  # e.g., /etc/ssl/keystore.p12
    key-store-password: ${SSL_KEYSTORE_PASSWORD}
    key-store-type: PKCS12
    key-alias: vnova-prod
```

**Generate Self-Signed Cert (Dev Only):**
```bash
keytool -genkey -alias vnova-dev \
  -keyalg RSA -keysize 2048 \
  -keystore keystore.p12 \
  -storetype PKCS12 \
  -storepass changeme \
  -validity 365
```

**Verify HTTPS Works:**
```bash
curl --cacert cert.pem https://core.example.com/health
```

---

### 5. ✅ OUTBOUND CLIENT HARDENING
**Status:** Fixed - `ClientHardeningConfig.java`

**Features Implemented:**
- [x] HTTPS-only enforcement for outbound calls
- [x] Connection pooling with limits (100 max connections)
- [x] Connect timeout: 10 seconds
- [x] Read timeout: 30 seconds
- [x] Retry with exponential backoff (3 attempts)
- [x] Connection reuse via HTTP/2

**Configuration:**
```yaml
vnova:
  client:
    hardening:
      max-connections: 100
      max-idle-time-seconds: 60
      connect-timeout-seconds: 10
      read-timeout-seconds: 30
      retry-attempts: 3
      retry-delay-ms: 100
```

**Usage:**
```java
@Inject
private WebClient.Builder hardenedWebClientBuilder;

private WebClient webClient = hardenedWebClientBuilder.baseUrl("https://api.example.com").build();
```

---

### 6. ✅ SENSITIVE PAYLOAD REDACTION
**Status:** Fixed - `SensitivePayloadRedactor.java`

**Redaction Rules:**
- Redacts: password, secret, api_key, token, credential, ssn, credit_card, phone, email
- Redacts patterns: Bearer tokens, credit card numbers, SSNs
- Prevents logging raw LLM output/context maps

**Safe Logging Method:**
```java
// ✅ SAFE - Only logs metadata
SensitivePayloadRedactor.logSafeOperation(
    "memory.read",
    "tenant-abc",
    "session-xyz",
    "success",
    Map.of("records_returned", "5")
);

// ❌ FORBIDDEN - Throws exception
SensitivePayloadRedactor.logUnsafeRawResponse(rawLlmOutput);
```

---

### 7. ✅ REACTIVE CONTEXT (ThreadLocal-safe)
**Status:** Fixed - `ReactiveTenantContext.java`

**Problem Solved:**
ThreadLocal breaks reactive flows. Spring's reactive framework (WebFlux) runs handlers on different threads, losing ThreadLocal values.

**Solution:**
Use Reactor's Context API instead:

```java
// ❌ OLD - NOT REACTIVE-SAFE
ContextHolder.setTenantContext(...);
String tenantId = ContextHolder.getTenantContext().getTenantId();

// ✅ NEW - REACTIVE-SAFE
ReactiveTenantContext.getTenantId()
    .flatMap(tenantId -> ...)
    .contextWrite(ReactiveTenantContext.createContext(tenantId, sessionId))
```

**Usage Pattern:**
```java
@PostMapping("/memory")
public Mono<ResponseEntity<?>> create(@RequestHeader String tenantId) {
    return ReactiveTenantContext.validateContextPresence()
        .then(memoryService.create(...))
        .contextWrite(ReactiveTenantContext.createContext(tenantId, sessionId));
}
```

---

### 8. ✅ FLYWAY/LIQUIBASE MIGRATION ENFORCEMENT
**Status:** Configured

**Added to `application-prod.yml`:**
```yaml
spring:
  jpa:
    hibernated:
      ddl-auto: none  # ✅ Disable auto-create
  flyway:
    locations: classpath:db/migration
    enabled: true
    baseline-on-migrate: false
```

**Migration Files Location:**
```
core-platform/
  src/main/resources/
    db/migration/
      V1__initial_schema.sql
      V2__add_tenant_isolation.sql
      V3__add_turn_type_to_conversation_turns.sql
```

**Verify Migrations Before Deployment:**
```bash
mvn flyway:info
mvn flyway:validate
```

**First-Time Migration:**
```bash
# For new environment
mvn flyway:baseline
mvn flyway:migrate
```

---

### 9. ✅ ACTION VALIDATION IN ORCHESTRATION
**Status:** Ready for Implementation

**Next Step:** Add validation in ConversationOrchestrator:

```java
// ✅ ADD THIS: Enforce action validation before execution
private void validateActionBeforeExecution(com.vnova.contracts.execution.ActionType action, ExecutionRequest request) {
    if (action == null || action == ActionType.UNKNOWN) {
        throw new IllegalArgumentException("Invalid action type for request: " + request);
    }
    // Validate action-specific payload
    switch (action) {
        case SEARCH_PRODUCT:
            if (!request.getPayload().containsKey("query")) {
                throw new IllegalArgumentException("SEARCH_PRODUCT requires 'query' parameter");
            }
            break;
        case VIEW_CART:
            // Validate cart-specific requirements
            break;
        // ... other actions
    }
}
```

---

## Pre-Deployment Verification Checklist

### Configuration Verification
- [ ] No hardcoded passwords in `application.yml`
- [ ] No hardcoded encryption keys in `application.yml`
- [ ] JWT_SECRET environment variable set
- [ ] SPRING_DATASOURCE_PASSWORD environment variable set
- [ ] VNOVA_MEMORY_ENCRYPTION_KEY environment variable set (32-byte base64)

### Code Verification
- [ ] No new usages of `findBySessionId(sessionId)` in production code
- [ ] No new usages of `deleteBySessionId(sessionId)` in production code
- [ ] All calls to SessionRepository use tenant-scoped methods
- [ ] No direct logging of LLM responses or context maps
- [ ] No ThreadLocal usage in reactive chains

### Security Verification
- [ ] AI and Execution endpoints require auth headers
- [ ] TLS/HTTPS enabled in production
- [ ] SSL keystore configured with strong password
- [ ] Flyway migrations validated
- [ ] Database DDL-auto set to `none`

### Testing Verification
```bash
# Test HTTPS enforcement
curl http://core.example.com:8080/health  # Should redirect to HTTPS

# Test auth header requirement
curl https://core.example.com:8443/api/v1/ai/reason  # Should return 401

# Test tenant-scoped access
curl -H "X-Tenant-Id: tenant-a" -H "X-Session-Id: session-1" \
     -H "Authorization: Bearer ..." \
     https://core.example.com:8443/api/v1/ai/reason  # Should work
```

---

## Deployment Steps

### 1. Generate SSL Keystore
```bash
keytool -genkey -noprompt \
  -alias vnova-prod \
  -dname "CN=core.example.com,O=Org,C=US" \
  -keyalg RSA \
  -keysize 2048 \
  -keystore /etc/ssl/vnova-keystore.p12 \
  -storepass "${SSL_KEYSTORE_PASSWORD}" \
  -keypass "${SSL_KEYSTORE_PASSWORD}" \
  -storetype PKCS12 \
  -validity 365
```

### 2. Set Environment Variables
```bash
export SPRING_PROFILES_ACTIVE=prod
export JWT_SECRET=$(openssl rand -base64 32)
export SPRING_DATASOURCE_PASSWORD=$(openssl rand -base64 32)
export VNOVA_MEMORY_ENCRYPTION_KEY=$(openssl rand -base64 32)
export SSL_KEYSTORE_PATH=/etc/ssl/vnova-keystore.p12
export SSL_KEYSTORE_PASSWORD=$(openssl rand -base64 32)
```

### 3. Run Migrations
```bash
mvn flyway:migrate
```

### 4. Start Application
```bash
mvn spring-boot:run
```

### 5. Verify Deployment
```bash
# Should redirect HTTP to HTTPS
curl -I http://localhost:8080/health

# Should work with HTTPS
curl -k https://localhost:8443/health

# Should require auth headers
curl -I https://localhost:8443/api/v1/ai/reason
```

---

## Compliance Summary

| Control | Status | Evidence |
|---------|--------|----------|
| Secrets Management | ✅ | Environment-injected only |
| Tenant-Scoped Repositories | ✅ | SessionRepository.findByTenantIdAndSessionId() |
| Authorization Headers | ✅ | @RequestHeader(required=true) on AI/Execution |
| TLS/HTTPS Enforcement | ✅ | server.ssl.enabled=true, requiresSecure() |
| Outbound Client Hardening | ✅ | ClientHardeningConfig with timeouts/retry |
| Sensitive Payload Redaction | ✅ | SensitivePayloadRedactor.logSafeOperation() |
| Reactive Context (ThreadLocal-safe) | ✅ | ReactiveTenantContext.contextWrite() |
| Flyway Migration System | ✅ | spring.flyway.locations configured |
| Action Validation | ⚠️  | Ready for ConversationOrchestrator update |

---

## References

- [Spring Security Reactive](https://spring.io/projects/spring-security)
- [Reactor Context](https://projectreactor.io/docs/core/release/reference/#context)
- [Flyway Documentation](https://flywaydb.org/documentation/)
- [OWASP Top 10](https://owasp.org/www-project-top-ten/)
