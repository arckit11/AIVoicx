# Memory Access Guard Layer Documentation

## Overview

The Memory Access Guard Layer is a centralized tenant validation mechanism that ensures all memory operations are protected against unauthorized cross-tenant access. It enforces strict isolation between tenant data at the service layer.

## Architecture

### Component: MemoryAccessValidator

**Location:** `com.vnova.core.memory.guard.MemoryAccessValidator`

**Type:** Stateless Spring Component (`@Component`)

**Purpose:** Centralize tenant validation before any memory operation

### Key Characteristics

- **Stateless:** No instance variables, safe for concurrent access
- **Reusable:** Injected into all services requiring tenant validation
- **Consistent:** All tenant checks performed through a single, tested validator
- **Secure:** Validates tenant context against entity tenant ID

## API Reference

### Method 1: validateTenantAccess(String entityTenantId)

```java
public void validateTenantAccess(String entityTenantId)
```

**Purpose:** Validates that the current tenant context has access to an entity with the given tenant ID.

**Parameters:**
- `entityTenantId`: The tenant ID of the entity being accessed

**Throws:**
- `MissingTenantContextException`: If no tenant context is set
- `TenantAccessDeniedException`: If entity's tenant doesn't match current tenant
- `IllegalStateException`: If tenant ID in context is null or blank

**Usage:**
```java
accessValidator.validateTenantAccess(memorySnapshot.getTenantId());
```

---

### Method 2: validateTenantAccessForSession(String sessionId, String entityTenantId)

```java
public void validateTenantAccessForSession(String sessionId, String entityTenantId)
```

**Purpose:** Validates that the current tenant context has access to an entity for a specific session.

**Parameters:**
- `sessionId`: The session ID being accessed
- `entityTenantId`: The tenant ID of the entity being accessed

**Throws:**
- `MissingTenantContextException`: If no tenant context is set
- `TenantAccessDeniedException`: If entity's tenant doesn't match current tenant
- `IllegalStateException`: If tenant ID in context is null or blank

**Exception Details:**
The thrown `TenantAccessDeniedException` includes:
- `sessionId`: The session being accessed
- `requestTenantId`: The current authenticated tenant
- `sessionTenantId`: The entity's tenant ID

**Usage:**
```java
accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId());
```

## Security Flow

### Data Access Protection

```
Request with Tenant Context
        ↓
TenantContextHolder.get() retrieves current tenant
        ↓
Load entity from database
        ↓
MemoryAccessValidator.validateTenantAccess(entity.tenantId)
        ↓
Compare: current tenant == entity tenant
        ├─→ MATCH: Continue operation ✓
        └─→ MISMATCH: Throw TenantAccessDeniedException ✗
```

### Exception Mapping

| Exception | HTTP Status | Description |
|-----------|------------|-------------|
| `TenantAccessDeniedException` | 403 Forbidden | Tenant mismatch detected |
| `MissingTenantContextException` | 401 Unauthorized | No tenant context available |
| `IllegalStateException` | 500 Internal Server Error | Invalid tenant context state |

## Integration Guide

### Step 1: Inject the Validator

```java
@Service
public class MemoryServiceImpl implements MemoryService {

    private final MemoryAccessValidator accessValidator;
    private final SessionRepository sessionRepository;
    // ... other dependencies

    public MemoryServiceImpl(MemoryAccessValidator accessValidator,
                            SessionRepository sessionRepository,
                            // ... other dependencies
                            ) {
        this.accessValidator = accessValidator;
        this.sessionRepository = sessionRepository;
    }
}
```

### Step 2: Add Validation at Key Points

#### Before Loading Data

```java
@Override
public Mono<MemorySnapshot> loadSnapshot(String sessionId) {
    return sessionRepository.findBySessionId(sessionId)
        .doOnNext(session -> {
            // GUARD: Validate tenant access
            accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId());
        })
        .flatMap(session -> /* load memory snapshot */);
}
```

#### Before Writing Data

```java
@Override
public Mono<Void> saveTurn(String sessionId, String userMessage, String assistantMessage) {
    String tenantId = getRequiredTenantId();

    return sessionRepository.findBySessionId(sessionId)
        .doOnNext(session -> {
            // GUARD: Validate tenant before saving
            accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId());
        })
        .flatMap(session -> /* save turn data */);
}
```

#### Before Deleting Data

```java
@Override
public Mono<Void> purgeSession(String sessionId) {
    return sessionRepository.findBySessionId(sessionId)
        .doOnNext(session -> {
            // GUARD: Validate tenant before deletion
            accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId());
        })
        .flatMap(session -> /* perform deletion */);
}
```

## Test Coverage

### Unit Tests: MemoryAccessValidatorTest

The component includes comprehensive unit tests covering:

#### Positive Test Scenarios
- ✓ Allows access when tenant IDs match
- ✓ Allows session access when tenant IDs match
- ✓ Handles various tenant ID formats
- ✓ Works correctly with mixed case sensitivity

#### Negative Test Scenarios
- ✓ Denies access when tenant IDs don't match
- ✓ Denies session access when tenant IDs don't match
- ✓ Rejects null entity tenant IDs
- ✓ Rejects empty entity tenant IDs
- ✓ Enforces case-sensitive comparison

#### Edge Cases & Robustness
- ✓ Throws exception when context is missing
- ✓ Handles whitespace in tenant IDs correctly
- ✓ Rejects multiple consecutive failed attempts
- ✓ Validates component is stateless across invocations
- ✓ Provides correct details in exception messages

### Running Tests

```bash
# Run MemoryAccessValidator tests
mvn test -Dtest=MemoryAccessValidatorTest

# Run with verbose output
mvn test -Dtest=MemoryAccessValidatorTest -X
```

## Best Practices

### 1. Always Validate at Entry Points
Validate immediately after loading an entity from the database:

```java
✓ GOOD:
sessionRepository.findBySessionId(sessionId)
    .doOnNext(session -> accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId()))
    .flatMap(session -> /* operation */);

✗ BAD:
sessionRepository.findBySessionId(sessionId)
    .flatMap(session -> /* operation without validation */);
```

### 2. Use Appropriate Validation Method

```java
✓ GOOD: Use validateTenantAccessForSession when session context is relevant
accessValidator.validateTenantAccessForSession(sessionId, entity.getTenantId());

✓ GOOD: Use validateTenantAccess for generic entity validation
accessValidator.validateTenantAccess(entity.getTenantId());
```

### 3. Handle Exceptions Appropriately

```java
✓ GOOD: Let exceptions propagate, GlobalExceptionHandler manages them
return sessionRepository.findBySessionId(sessionId)
    .doOnNext(session -> accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId()))
    // No catch block needed, mapped to HTTP 403

✗ BAD: Catching and swallowing security exceptions
try {
    accessValidator.validateTenantAccess(entity.getTenantId());
} catch (TenantAccessDeniedException e) {
    // Don't suppress security exceptions!
}
```

### 4. Performance Considerations

- Validation is **O(1)** - simple string comparison
- No database lookups required
- ~100ns per validation (negligible overhead)
- Safe to validate on every data access

### 5. Transaction Boundaries

Place validation within transaction boundaries:

```java
✓ GOOD:
@Transactional
public Mono<Void> updateContext(String sessionId, Map<String, Object> updates) {
    return sessionRepository.findBySessionId(sessionId)
        .doOnNext(session -> accessValidator.validateTenantAccessForSession(sessionId, session.getTenantId()))
        .flatMap(/* operation */);
}
```

## Common Patterns

### Pattern 1: Session-Based Validation
Use when validating access related to a session:
```java
accessValidator.validateTenantAccessForSession(sessionId, entity.getTenantId());
```

### Pattern 2: Generic Entity Validation
Use for validating access to any entity:
```java
accessValidator.validateTenantAccess(entity.getTenantId());
```

### Pattern 3: Reactive Chain Validation
Use in Mono/Flux chains:
```java
return repository.findById(id)
    .doOnNext(entity -> accessValidator.validateTenantAccess(entity.getTenantId()))
    .flatMap(entity -> /* continue */);
```

## Troubleshooting

### Issue: MissingTenantContextException

**Cause:** No tenant information in current request context.

**Solution:**
1. Verify TenantContextFilter is registered
2. Check request includes valid authentication
3. Verify TenantContext is properly initialized

### Issue: TenantAccessDeniedException

**Cause:** Current tenant doesn't have access to the requested resource.

**Solution:**
1. Verify user is authenticated as correct tenant
2. Check that entity belongs to correct tenant
3. Review request tenant context setup

### Issue: IllegalStateException: "Tenant ID cannot be null or blank"

**Cause:** Tenant context exists but tenant ID is null/blank.

**Solution:**
1. Verify TenantContextFilter properly extracts tenant ID
2. Check that authentication token includes tenant information
3. Validate TenantContext constructor doesn't accept null values

## Security Considerations

### Threat Models Mitigated

1. **Cross-Tenant Data Access:** Prevents accessing another tenant's memory data
2. **Privilege Escalation:** Blocks unauthorized access attempts
3. **Data Leakage:** Enforces strict isolation between tenant data
4. **Session Hijacking:** Validates tenant authority on every operation

### Defense in Depth

The guard layer is part of a multi-layered security approach:
- **Filter Layer:** TenantContextFilter sets tenant context
- **Guard Layer:** MemoryAccessValidator enforces access rules
- **Exception Handler:** GlobalExceptionHandler maps violations to HTTP 403
- **Database:** Tenant ID indexed for efficient querying

## Metrics & Monitoring

### Recommended Monitoring

```
# Track denied access attempts
metric: security.tenant_access_denied_count

# Monitor validation performance
metric: memory.access_validation_duration_ms

# Track validation success rate
metric: security.tenant_validation_success_rate
```

## Future Enhancements

1. **Audit Logging:** Log all access validation events
2. **Rate Limiting:** Rate limit failed validation attempts
3. **Caching:** Cache validation results for frequently accessed tenants
4. **Metrics:** Export validation metrics to monitoring systems
5. **Conditional Access:** Support role-based access patterns

## References

- [TenantContextHolder API](../context/TenantContextHolder.java)
- [TenantAccessDeniedException](../exception/TenantAccessDeniedException.java)
- [Security Configuration](../config/SecurityConfig.java)
- [Tenant Context Filter](../filter/TenantContextFilter.java)
