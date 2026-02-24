# Core Platform — Logging & Diagnostics

## Structured Logging

The platform uses **SLF4J + Logback** with profile-aware structured logging.

### Log Format by Environment

| Profile | Console Format | File Format | Config |
|---------|---------------|-------------|--------|
| `local` | Human-readable | Human-readable | `logback-spring.xml` |
| `dev` | Human-readable | Human-readable | `logback-spring.xml` |
| `staging` | **JSON (ECS)** | **JSON (ECS)** | `logback-spring.xml` + `application-staging.yml` |
| `prod` | **JSON (ECS)** | **JSON (ECS)** | `logback-spring.xml` + `application-prod.yml` |

### Log Schema (Structured JSON)

Every structured log entry includes these standard fields:

| Field | Source | Example |
|-------|--------|---------|
| `@timestamp` | Logback | `2026-02-24T14:30:00.000Z` |
| `log.level` | Logback | `INFO` |
| `logger_name` | Logback | `com.vnova.core.bootstrap.CoreStartupOrchestrator` |
| `thread_name` | Logback | `main` |
| `message` | Logback | `[BOOT] Core Platform initialized successfully.` |
| `bootInstanceId` | MDC | `4c330880-bf98-4143-b9b3-0829a16787e1` |
| `service.name` | MDC | `core-platform` |
| `service.version` | MDC | `1.0.0-SNAPSHOT` |
| `environment` | MDC | `LOCAL` |
| `tenantId` | MDC | `tenant-123` (per-request) |
| `sessionId` | MDC | `session-abc` (per-request) |

---

## Log Level Configuration

### Default Levels (application.yml)

```yaml
logging:
  level:
    root: INFO
    com.vnova: INFO
    org.springframework: WARN
    org.hibernate: WARN
    io.netty: WARN
    reactor.netty: WARN
```

### Per-Profile Overrides

| Profile | `com.vnova` | `org.springframework` | `org.hibernate` |
|---------|-------------|-----------------------|------------------|
| `local` | DEBUG | INFO | DEBUG (SQL) |
| `dev` | DEBUG | INFO | — |
| `staging` | INFO | WARN | WARN |
| `prod` | WARN | WARN | ERROR |

### Changing Log Levels

**Option 1: Environment Variable** (no code change)
```bash
# Override any logger level via env var
LOGGING_LEVEL_COM_VNOVA=DEBUG java -jar core-platform.jar
```

**Option 2: Application Property** (command line)
```bash
java -jar core-platform.jar --logging.level.com.vnova=DEBUG
```

**Option 3: Runtime (no restart)** via Actuator
```bash
# View current level
curl http://localhost:8081/actuator/loggers/com.vnova

# Change level at runtime
curl -X POST http://localhost:8081/actuator/loggers/com.vnova \
  -H "Content-Type: application/json" \
  -d '{"configuredLevel": "DEBUG"}'
```

---

## Boot Lifecycle Logs

### Startup

```
[BOOT] BootInstanceId=<uuid>
[BOOT] Starting Core Platform Initialization...
[BOOT] Initializing CoreConfigurationModule...
[BOOT] CoreConfigurationModule initialized successfully.
[BOOT] Initializing IdentityModule...
[BOOT] IdentityModule initialized successfully.
[BOOT] Initializing MemoryModule...
[BOOT] MemoryModule initialized successfully.
[BOOT] Core Platform initialized successfully.
==========================================================
 vNova Core Platform — Started Successfully
==========================================================
 Service Name      : core-platform
 Service Version   : 1.0.0-SNAPSHOT
 Boot Instance ID  : <uuid>
 Active Profiles   : local
 Resolved Env      : LOCAL
==========================================================
```

### Shutdown — Graceful

```
[BOOT][SHUTDOWN][GRACEFUL]
  BootInstanceId=<uuid>
  Service=core-platform
  Version=1.0.0-SNAPSHOT
  Environment=local
  Timestamp=2026-02-24T08:54:49Z
[BOOT] Shutdown log completed.
```

### Shutdown — Error

```
[BOOT][SHUTDOWN][ERROR]
  BootInstanceId=<uuid>
  Service=core-platform
  Version=1.0.0-SNAPSHOT
  Environment=local
  Timestamp=2026-02-24T08:54:46Z
[BOOT] Shutdown log completed.
```

## Quick Reference

| Tag | Meaning |
|-----|---------|
| `[GRACEFUL]` | All modules initialized; normal shutdown |
| `[ERROR]` | Shutdown before initialization completed |
| `BootInstanceId` | Correlates startup ↔ shutdown for a single run |
