This document outlines the structured startup sequence of the Core AI Platform, ensuring a production-grade, fail-fast bootstrap process.

## High-Level Summary

### Startup Flow
- **User** → Triggers application launch.
- **Core** → Initializes Spring context, identifies environment, and generates a unique `BootID`.
- **DB** → Establishes and validates database connectivity (fail-fast check).
- **Ready** → Opens the traffic gate; service is officially `READY`.

### Shutdown Flow
- **Signal** → Receives termination signal (`SIGTERM`/`SIGINT`).
- **Stop Traffic** → Rejects new incoming requests immediately.
- **Finish Requests** → Allows in-flight requests to complete within a 20s grace period.
- **Close Context** → Logs final metrics, cleans up resources, and terminates.

## 1. Application Boot Phases

The startup sequence is divided into five distinct stages:

### Phase 1: Bootstrap & Identification
- **BootID Generation**: A unique, time-prefixed identifier (e.g., `boot-20260224-120000-abcd1234`) is generated via `BootContext`.
- **Event Logging**: `LifecycleEventLogger` (registered via `spring.factories`) captures early events like `ApplicationStartingEvent` and `ApplicationEnvironmentPreparedEvent`.
- **Audit Trace**: All startup logs are prefixed with `[BOOTSTRAP]` and contain the `BootID`.

### Phase 2: Configuration Validation
- **Strict Binding**: The application uses immutable `@ConfigurationProperties` (e.g., `PlatformProperties`) with constructor binding.
- **Fail-Fast Validation**: Jakarta Validation (`@NotBlank`, `@Min`, etc.) ensures essential properties like `jwtSecret` or `environment` are valid. Invalid configs stop the startup immediately.
- **Strict Policy**: Bean definition overriding and circular references are disabled in `application.yml` to enforce a clean architecture.

### Phase 3: Infrastructure Initialization
- **DB Migration/Connectivity**: The application initializes the Spring context and establishes database connections.
- **Open-In-View**: Disabled to prevent accidental database sessions during view rendering.

### Phase 4: Post-Context Runners
- **Database Validation**: `DatabaseValidationRunner` (an `ApplicationRunner`) executes a `SELECT 1` check.
- **Fatal Error Handling**: If the database is unreachable, a `RuntimeException` is thrown, aborting the startup.

### Phase 5: Readiness Signaling
- **Traffic Gate**: Incoming business traffic is blocked by `ReadinessGatedFilter` and returns `503 Service Unavailable`.
- **Health Signal**: `CoreStartupOrchestrator` signals `systemReady = true`.
- **Readiness Probes**: The `/internal/readiness` endpoint now returns `200 OK`, and the traffic gate opens.

## 2. Shutdown Lifecycle

The platform captures clean shutdown metrics to ensure visibility during scaling or maintenance:

### Phase 1: Termination Signal
- **Trigger Sources**:
    - **Cloud/K8s**: `SIGTERM` signal sent to the PID 1.
    - **Local Shell**: `Ctrl+C` (`SIGINT`).
    - **IDE/Console**: Stop button sends a termination request.
- **Graceful Window**: Spring Boot enables a 20-second grace period (via `server.shutdown: graceful`). New requests are rejected immediately, while in-flight requests are allowed to finish.
- **Context Closed**: Spring triggers `ContextClosedEvent`, signaling beans to start cleanup.

### Phase 2: Metrics and Resource Handling
- **Session Audit**: `ShutdownEventListener` queries the `SessionTracker` to log the final active `WebSession` count.
- **Database Tracking**: HikariCP starts closing the connection pool. Any active transactions are given the grace window to commit before hard closure.
- **AI/Plugin Tracking**: Long-running asynchronous tasks (AI inference or plugin executions) are monitored.

### Phase 3: Resource Cleanup & Exit
- **Log Emission**: The following structured logs are emitted:
    - `[BOOTSTRAP] Shutdown sequence initiated | Active Sessions={count} | BootID={id} | Timestamp={time}`
    - `[BOOTSTRAP] Shutdown sequence completed`
- **JVM Exit**: Once all beans are destroyed and the grace period expires (or all requests finish), the JVM process terminates.

## 3. Impact on In-Flight Operations

The 20-second graceful shutdown period has specific implications for our modular architecture:

- **AI Inference Calls**: If a request is currently waiting for an external AI provider (e.g., OpenAI, Gemini), the server will wait for up to 20 seconds for the response to return to the client. If the call exceeds this window, the connection is closed.
- **Plugin Execution**: Long-running plugin tasks (e.g., batch processing, heavy computation) will be given the same 20-second window to finish. 
- **Recommendation**: Plugins and AI clients should implement internal timeouts slightly *shorter* than 20 seconds to allow for clean local cleanup before the hard termination.

## 2. Configuration Validation Detail

We utilize a "Fail-Fast" approach to configuration:
- **Location**: `com.vnova.core.config.PlatformProperties`
- **Mechanism**: `@Validated` at the class level.
- **Requirement**: Application will NOT start if a required property is missing or fails constraints.

## 3. Database Initialization & Health

- **Dev Profile**: Default profile uses an in-memory H2 database (`application-dev.yml`).
- **Connection Check**: Performed by `JdbcTemplate` during the `ApplicationRunner` phase.
- **Monitoring**: Integration with Spring Boot Actuator (`/actuator/health`).

## 4. Readiness Signal Logic

The system is considered "Ready" only when:
1. The Spring Application Context has fully started.
2. The Database is reachable and returning data.
3. The `CoreStartupOrchestrator` has set the readiness flag.

## 5. Failure Scenarios

| Scenario | Behavior | Resolution |
| :--- | :--- | :--- |
| **Missing required property** | Context fails to load; validation error in logs. | Add missing property to `application.yml`. |
| **Database Unreachable** | `DatabaseValidationRunner` throws RuntimeException. | Check DB status or credentials. |
| **Circular Bean Reference** | Application fails to start (Strict Policy). | Refactor dependency graph to be acyclic. |
| **Early Request** | `ReadinessGatedFilter` returns 503. | Wait for `/internal/readiness` to report `READY`. |
| **Shutdown Timeout** | In-flight requests are force-killed after 20s. | Ensure AI/Plugin calls have internal timeouts < 20s. |
| **Zombie Process** | Process fails to exit after `SIGTERM`. | Orchestrator (K8s) will send `SIGKILL` after grace period. |
