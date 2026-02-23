# Core Platform — Restart Traceability

## BootInstanceId

Each application startup generates a unique UUID (`BootInstanceId`), stored in `CoreStartupOrchestrator`. This allows operators to correlate startup and shutdown events across log aggregation tools.

## Log Formats

### Startup

```
[BOOT] BootInstanceId=<uuid>
[BOOT] Starting Core Platform Initialization...
[BOOT] Initializing CoreConfigurationModule...
[BOOT] Initializing IdentityModule...
[BOOT] Initializing MemoryModule...
[BOOT] Core Platform initialized successfully.
```

### Shutdown — Graceful

Logged when all modules initialized successfully before shutdown:

```
[BOOT][SHUTDOWN][GRACEFUL]
  BootInstanceId=<uuid>
  Service=core-platform
  Version=1.0.0-SNAPSHOT
  Environment=default
  Timestamp=2026-02-23T07:00:00Z
[BOOT] Shutdown log completed.
```

### Shutdown — Error

Logged when shutdown occurs before initialization completed:

```
[BOOT][SHUTDOWN][ERROR]
  BootInstanceId=<uuid>
  Service=core-platform
  Version=1.0.0-SNAPSHOT
  Environment=default
  Timestamp=2026-02-23T07:00:00Z
[BOOT] Shutdown log completed.
```

### Startup Failure

If a module fails during initialization:

```
[BOOT][ERROR] Module=<ModuleName> | Reason=<message>
[BOOT][ERROR] Stacktrace for <ModuleName> failure:
  <stacktrace>
```

## Quick Reference

| Tag | Meaning |
|-----|---------|
| `[GRACEFUL]` | All modules initialized; normal shutdown |
| `[ERROR]` | Shutdown before initialization completed |
| `BootInstanceId` | Correlates startup ↔ shutdown for a single run |
