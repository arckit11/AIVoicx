# Architectural Standard: Bootstrap Definition of Ready (DoR)

This document defines the formal criteria that must be met for a Core AI Platform instance to be considered "Operationally Ready." This standard ensures consistency, reliability, and observability across all environments.

## 1. Initialization Core Benchmarks
The platform initialization is considered successful only when the following quantifiable criteria are met:

- **Quantifiable Startup Time**: The application context must transition from `STARTING` to `READY` within **45 seconds** (measured from PID start to first 200 OK on `/internal/readiness`).
- **Context Integrity**: No `BeanCreationException` or context refresh failures.
- **Fail-Fast Compliance**: 100% of mandatory `@ConfigurationProperties` must be validated by the Jakarta engine before the context refresh completes.

## 2. Infrastructure & Connectivity
- **Connectivity Validation**: The `DatabaseValidationRunner` must execute a synchronous `SELECT 1` query via `JdbcTemplate` successfully.
- **Connection Pool State**: HikariCP must report an active pool status with at least 1 idle connection available immediately after startup.
- **Circuit Breakers**: All downstream service circuit breakers (AI providers, External Plugins) must initialize in the `CLOSED` state.

## 3. Observability & Traceability
A "Ready" instance must adhere to the platform's multi-stage logging and correlation standards:

- **Correlation ID (BootID)**: Every log line emitted during the bootstrap and runtime phases MUST include the time-prefixed `BootID` (Format: `boot-YYYYMMDD-HHMMSS-UUID`).
- **Structured Prefixes**: 100% of lifecycle-related logs must use the `[BOOTSTRAP]` prefix for log aggregation and filtering.
- **Metadata Exposure**: The `/actuator/info` and `/internal/readiness` endpoints must correctly report the current Git commit ID and implementation version.

## 4. Security & Configuration
- **Property Immutability**: All platform properties must be bound as immutable objects (constructor binding) to prevent runtime configuration drift.
- **Secret Sanitization**: No sensitive platform secrets (e.g., `jwtSecret`) may be exposed in startup logs or environment metrics.
- **Fail-Fast Enforcement**: The platform MUST trigger a JVM shutdown (exit code != 0) if any critical readiness check fails.

## 5. Traffic & Lifecycle Stability
- **Traffic Gating**: The `ReadinessGatedFilter` must return `503 Service Unavailable` for all business traffic until the `CoreStartupOrchestrator` signals readiness.
- **Graceful Shutdown Readiness**: The `ShutdownEventListener` must be registered and capable of capturing the final `WebSession` count before process termination.
- **Grace Period**: The server must respect the 20-second `shutdown: graceful` window to allow in-flight operations to complete.

## 6. Measurable Success Matrix

| Requirement | Metric | Threshold |
| :--- | :--- | :--- |
| **Startup Speed** | First Readiness Response | < 45s |
| **Log Integrity** | BootID Coverage | 100% |
| **Validation** | Jakarta Constraint Violations | 0 |
| **DB Latency** | Initial SELECT 1 probe | < 250ms |
| **API Availability** | /internal/readiness | Status: READY |
