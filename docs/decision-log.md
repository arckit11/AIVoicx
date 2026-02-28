# Decision Log

## DR-001: Multi-Module Maven Structure
**Date:** 2026-02-20
**Decision:** Use Maven multi-module with shared libraries
**Rationale:** Enables independent deployment of services while sharing contracts and models. Prevents drift between service APIs.

## DR-002: Pure Java Shared Contracts
**Date:** 2026-02-20
**Decision:** `shared-contracts` has zero Spring dependencies
**Rationale:** Keeps the contract layer framework-agnostic, making it usable by any JVM-based service or test harness.

## DR-003: PostgreSQL for Memory
**Date:** 2026-02-20
**Decision:** Use PostgreSQL for conversation memory in `core-platform`
**Rationale:** ACID guarantees for conversation state, rich query capabilities for analytics, and wide operational tooling support.

## DR-004: Stateless AI Platform
**Date:** 2026-02-20
**Decision:** AI platform has no database
**Rationale:** Simplifies horizontal scaling. All context is passed in via the request from core-platform.

## DR-005: In-Memory Execution State
**Date:** 2026-02-20
**Decision:** Product catalog and carts are in-memory for the execution layer
**Rationale:** Simulation-first approach. Will be backed by real services in production.

## DR-006: Thread-Local Context Propagation
**Date:** 2026-02-20
**Decision:** Use `ThreadLocal` for tenant/session context
**Rationale:** Simple, well-understood pattern for request-scoped context in synchronous Spring MVC applications.

## DR-007: Java 25 Records for DTOs
**Date:** 2026-02-20
**Decision:** Use Java records for all contract types
**Rationale:** Immutability by default, compact syntax, built-in equals/hashCode/toString.

## DR-008: Chronological Memory Ordering
**Date:** 2026-02-26
**Decision:** Retrieve conversation history ordered by `createdAt` (timestamp) with `turnNumber` as a secondary sort key.
**Rationale:** Ensures replayability and context consistency even if turns are processed out of sequence or if the system clock has minor drift. Absolute time is the most reliable anchor for conversation context.
