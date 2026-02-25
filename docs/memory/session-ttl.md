# Session TTL Policy

## Overview

The Memory & Context module uses a **sliding-window inactivity timeout** to
automatically expire abandoned sessions. Every valid session interaction
(turn save, context update) resets the clock by updating `lastActiveAt`.

## Configuration

All values are centrally managed in `application.yml` — no hardcoded constants
exist in Java classes.

```yaml
memory:
  session:
    ttl-minutes: 15            # Inactivity timeout (minutes)
    cleanup-rate-minutes: 5    # Background cleanup interval (minutes)
```

| Property | Type | Default | Constraint |
|---|---|---|---|
| `memory.session.ttl-minutes` | `int` | `15` | ≥ 1 |
| `memory.session.cleanup-rate-minutes` | `int` | `5` | ≥ 1 |

## How It Works

1. **On every interaction** — `MemoryServiceImpl.saveTurn()` sets
   `SessionEntity.lastActiveAt = Instant.now()`.
2. **Background scheduler** — `SessionCleanupScheduler` runs on a fixed rate
   driven by `cleanup-rate-minutes`. It finds all sessions whose
   `lastActiveAt` is older than `Instant.now() - ttlMinutes` and purges them.
3. **Sliding window** — because `lastActiveAt` is updated on each interaction,
   the effective TTL resets automatically (sliding expiration).

## Validation

The `SessionMemoryProperties` class is annotated with `@Validated` and
`@Min(1)` on both properties. If an invalid value is provided (zero or
negative), the application **will refuse to start** with a clear error message.

## Extension Points

- **Per-tenant TTL overrides** — the properties class can be extended with a
  `Map<String, Integer> tenantOverrides` to support different timeouts per
  tenant without changing the public API.

## Redis Integration

Sessions are stored in Redis with native key expiration. Expired keys are
evicted automatically by the Redis server — no background cleanup is needed.

**Sliding TTL:** Write operations (`createSession`, `updateSession`,
`refreshTtl`) reset the key's expiration to the full configured duration.
Read operations (`getSession`, `sessionExists`) never modify the TTL.

### Key Format

```
session:{tenantId}:{sessionId}
```

### TTL Behaviour

| Operation | Redis Command | Resets TTL? |
|---|---|---|
| `createSession(...)` | `SET key data EX <ttl>` | ✅ Yes |
| `updateSession(...)` | `SET key data EX <ttl>` | ✅ Yes |
| `refreshTtl(...)` | `EXPIRE key <ttl>` | ✅ Yes |
| `getSession(...)` | `GET key` | ❌ No |
| `sessionExists(...)` | `EXISTS key` | ❌ No |
| `deleteSession(...)` | `DEL key` | N/A |
| TTL expires | — | Key auto-deleted |

### Configuration

Redis connection defaults are configured in `application.yml`:

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
```

## Related Components

| Component | Role |
|---|---|
| `SessionMemoryProperties` | Config binding & validation |
| `SessionMemoryService` | Redis CRUD with native TTL |
| `RedisSessionConfig` | `ReactiveRedisTemplate` bean setup |
| `SessionCleanupScheduler` | Scheduled purge of DB sessions |
| `MemoryServiceImpl` | Updates `lastActiveAt` on interactions |
| `SessionEntity` | Stores `lastActiveAt` timestamp |
