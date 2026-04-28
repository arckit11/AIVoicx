# WebFlux Migration Audit

## Current State

This repository is now **mostly WebFlux-native on its main runtime paths**, but it is **not yet fully reactive end to end**.

The biggest architectural shift is already done:

- `backend/ai-platform/ai-platform`
  - now runs on `spring-boot-starter-webflux`
  - no longer depends on `spring-boot-starter-web`
  - uses a reactive correlation filter at the HTTP edge
  - still contains blocking persistence and one synchronous client wrapper

- `backend/execution-layer`
  - runs on `spring-boot-starter-webflux`
  - product, cart, and order HTTP flows now use reactive controller and plugin contracts
  - main commerce/plugin request path is reactive

- `backend/core-platform/core-platform`
  - main HTTP, plugin, commerce, LLM, SSE, and turn-processing worker paths are reactive
  - outbound ElevenLabs HTTP calls use `WebClient`
  - servlet-style request context fallback has been removed
  - no Reactor `.block()` calls remain in `src/main/java`
  - still carries some blocking infrastructure dependencies and compatibility wrappers

## What Has Been Migrated

### HTTP stack

- `backend/ai-platform/ai-platform/pom.xml`
  - servlet MVC starter removed

- `backend/ai-platform/ai-platform/src/main/java/com/vnova/ai/llm/context/CorrelationIdFilter.java`
  - migrated from servlet filter style to reactive `WebFilter`

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/controller/TurnStreamController.java`
  - migrated from servlet SSE to reactive SSE

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/stream/TurnStreamRegistry.java`
  - now supports reactive stream delivery

### Outbound HTTP

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/providers/ElevenLabsTtsProvider.java`
  - migrated to `WebClient`

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/pipeline/providers/ElevenLabsSttProvider.java`
  - migrated to `WebClient`

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/config/CentralizedRestTemplateConfig.java`
  - removed

### Request context and runtime context propagation

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/authorization/ReactiveRequestContext.java`
  - servlet fallback removed

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/authorization/ReactiveTenantContext.java`
  - tenant resolution now follows reactive request/security context

- `backend/ai-platform/ai-platform/src/main/java/com/vnova/ai/llm/support/ReactiveRequestContext.java`
  - added to support Reactor-native request context usage

### Commerce and plugin contracts

- `backend/execution-layer/src/main/java/com/vnova/execution/plugin/ProductCatalogPlugin.java`
  - `List` / `Optional` contract replaced with `Flux` / `Mono`

- `backend/execution-layer/src/main/java/com/vnova/execution/plugin/ProductExecutionGateway.java`
  - migrated to reactive gateway contract

- `backend/execution-layer/src/main/java/com/vnova/execution/commerce/plugin/CartPlugin.java`
  - migrated to `Mono` contract

- `backend/execution-layer/src/main/java/com/vnova/execution/commerce/plugin/OrderPlugin.java`
  - migrated to `Mono` contract

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/commerce/controller/ProductController.java`
  - now uses reactive controller methods

- `backend/execution-layer/src/main/java/com/vnova/execution/commerce/controller/CommerceController.java`
  - now uses reactive controller methods

- `backend/execution-layer/src/main/java/com/vnova/execution/commerce/controller/ExecutionProductController.java`
  - now uses reactive controller methods

### Core plugin execution path

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/plugin/PluginActionHandler.java`
  - supports reactive execution

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/plugin/PluginExecutorService.java`
  - executes handlers through a reactive path with timeout handling

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/agent/AgentExecutionRunner.java`
  - integrated with reactive plugin execution

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/commerce/plugin/OrderStatusPluginHandler.java`
  - no longer blocks on plugin invocation

### LLM and resilience flow

- `backend/shared-contracts/shared-contracts/src/main/java/com/vnova/contracts/llm/LLMAdapter.java`
  - now exposes reactive generation contract

- `backend/shared-contracts/shared-contracts/src/main/java/com/vnova/contracts/llm/LLMService.java`
  - now exposes reactive generation contract

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/llm/adapters/GeminiAdapter.java`
  - now exposes reactive generation path

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/llm/internal/DefaultLLMService.java`
  - migrated to native reactive generation and recording flow

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/llm/LoggingLLMService.java`
  - migrated to native reactive generation and recovery flow

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/resilience/DecisionResolver.java`
  - supports reactive fallback decisions

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/resilience/RecoveryManager.java`
  - supports reactive recovery flow

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/logging/AuditEventService.java`
  - supports reactive audit flow

### Worker and execution tracing path

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/turn/service/TurnProcessingWorker.java`
  - main turn-processing flow migrated off direct Reactor `.block()`

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/execution/service/ExecutionRecorder.java`
  - reactive path is primary; sync methods are compatibility wrappers

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/logging/ExecutionStepLogger.java`
  - reactive path is primary; sync methods are compatibility wrappers

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/execution/service/ExecutionReplay.java`
  - reactive APIs added; sync methods now delegate to them

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/execution/probe/ExecutionTraceProbeRunner.java`
  - moved to reactive seeding and generation flow

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/bootstrap/DatabaseValidationRunner.java`
  - no longer uses Reactor `.block()`

## Verified Runtime Status

### `core-platform`

- `src/main/java` no longer contains Reactor `.block()` calls
- the only remaining `.block(` text match is `FlowControlDecision.block(...)`, which is a domain method name, not reactive blocking

### `execution-layer`

- request-path product/cart/order contracts are reactive
- remaining `.block()` usage is currently in tests only

### `ai-platform`

- HTTP entry path is reactive
- blocking persistence still remains

## Remaining Gaps

These are the main blockers before the system can be called fully WebFlux-native.

### 1. Blocking persistence is still present

- `backend/ai-platform/ai-platform/pom.xml`
  - still includes `spring-boot-starter-data-jpa`

- `backend/ai-platform/ai-platform/src/main/java/com/vnova/ai/llm/audit/LlmAuditRepository.java`
  - `JpaRepository`

- `backend/ai-platform/ai-platform/src/main/java/com/vnova/ai/llm/usage/LlmUsageRepository.java`
  - `JpaRepository`

- `backend/ai-platform/ai-platform/src/main/java/com/vnova/ai/llm/usage/TenantUsageQueryService.java`
  - uses `EntityManager`

- `backend/core-platform/core-platform/pom.xml`
  - still includes `spring-boot-starter-data-jpa`
  - still includes `spring-boot-starter-jdbc`

This is the largest remaining architectural gap.

### 2. `core-platform` still carries servlet/container-era dependencies

- `backend/core-platform/core-platform/pom.xml`
  - still includes `spring-boot-starter-tomcat`

That does not necessarily mean the runtime path is servlet-based now, but it does mean the module is not yet dependency-clean for a pure WebFlux runtime.

### 3. Some synchronous compatibility wrappers still exist

- `backend/core-platform/core-platform/src/main/java/com/vnova/core/execution/service/ExecutionRecorder.java`
- `backend/core-platform/core-platform/src/main/java/com/vnova/core/logging/ExecutionStepLogger.java`
- `backend/core-platform/core-platform/src/main/java/com/vnova/core/execution/service/ExecutionReplay.java`

These wrappers now delegate to reactive implementations, which is much better than earlier `.block()` usage, but they still preserve imperative call sites.

### 4. `ai-platform` still has a synchronous client edge

- `backend/ai-platform/ai-platform/src/main/java/com/vnova/ai/client/LLMClient.java`
  - currently calls `.block()` in the synchronous convenience method

If `ai-platform` is meant to be fully reactive on its main runtime path, this class should either expose a reactive contract only or isolate the synchronous method as a non-runtime compatibility adapter.

## Practical Meaning of the Current State

The project is **no longer in the original mixed MVC/WebFlux shape** that started this migration.

The main runtime path across:

- HTTP ingress
- outbound HTTP
- commerce/plugin execution
- LLM execution
- resilience/recovery
- SSE streaming
- turn-processing worker flow

is now substantially reactive.

The work that remains is mostly:

1. removing blocking persistence from request/runtime paths
2. cleaning dependency leftovers such as Tomcat/JPA/JDBC where no longer needed
3. shrinking or eliminating compatibility wrappers

## Updated Success Criteria

The architecture should be considered fully WebFlux-native when:

- runtime modules do not rely on servlet-only APIs
- request and worker execution paths stay reactive end to end
- outbound HTTP is non-blocking
- persistence on runtime paths is reactive, or explicitly isolated behind deliberate compatibility boundaries
- controller, service, plugin, and adapter contracts consistently use `Mono` / `Flux`
- runtime modules no longer carry unnecessary servlet/JPA/JDBC/Tomcat dependencies
