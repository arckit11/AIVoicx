# Memory & Context System

## Scope

This document describes the additive `memory.record` module introduced for deterministic, versioned context storage.

The module is isolated from existing conversation/session memory flows and does not change shared contracts.

## Endpoints

Base path: `/memory`

- `GET /memory/{namespace}/{key}?version=`
  - Returns latest active record, or a specific version.
- `GET /memory?namespace=&agent=&session=&version=&page=&size=`
  - Query endpoint with filtering and pagination.
- `GET /memory/history/{namespace}/{key}?page=&size=`
  - Version history endpoint.
- `POST /memory`
  - Create a memory record (create-only + idempotent).
- `PUT /memory/{namespace}/{key}`
  - Update with optimistic version check.
- `DELETE /memory/{namespace}/{key}?expectedVersion=&deletedBy=&reason=`
  - Soft delete (append tombstone version).
- `POST /memory/rollback/{namespace}/{key}`
  - Roll back to a previous version by creating a new version from historical state.

## Namespace Model

Canonical namespace format:

`service:agent:session[:user]`

Isolation dimensions:

- `service`
- `agent`
- `session`
- `user` (optional)

## Data Model

Memory record fields:

- `id` (UUID)
- `namespace`
- `service`
- `agent`
- `session`
- `user`
- `key`
- `value` (JSON)
- `version`
- `createdAt`
- `updatedAt`
- `ttlSeconds`
- `expiresAt`
- `metadata`
- `createdBy`
- `checksum`
- `deleted`
- `idempotencyKey`

Storage behavior:

- append-only versions
- deterministic checksum (`SHA-256`) on canonical JSON
- encrypted payload storage (`AES-GCM`)

## Deterministic Behavior

- No silent overwrite: `PUT` and `DELETE` require optimistic version checks.
- Strict version ordering: repository locks per `{namespace,key}`.
- Idempotent create/update: repeated idempotency key + same checksum returns existing version.
- Reproducible serialization: sorted JSON serialization for checksum and encryption payload source.

## Lifecycle

- TTL is enforced via `expiresAt`.
- Scheduled cleanup removes expired records:
  - `MemoryLifecycleScheduler`
  - configurable via `vnova.memory.record.expiry-scan-ms`
- Retention policy trims historical versions per key:
  - `vnova.memory.record.max-history-per-key`
- Rollback support:
  - creates a new version copied from a historical target version.

## Security Model

Memory module uses authenticated context plus memory roles and namespace checks:

- Read roles (default):
  - `ROLE_MEMORY_READ`, `ROLE_MEMORY_WRITE`, `ROLE_MEMORY_ADMIN`
- Write roles (default):
  - `ROLE_MEMORY_WRITE`, `ROLE_MEMORY_ADMIN`
- Namespace prefix restrictions:
  - `vnova.memory.record.allowed-namespace-prefixes`

If no authorities are present in authentication, the module applies a backward-compatible fallback role (`ROLE_MEMORY_ADMIN`) to avoid breaking existing JWT flows.

## Observability

Metrics:

- `memory_read_count`
- `memory_write_count`
- `cache_hit_rate`
- `memory_conflicts`
- `expired_records_removed`

Tracing:

- each operation is wrapped in Micrometer `Observation` scopes:
  - `memory.create`
  - `memory.update`
  - `memory.read`
  - `memory.query`
  - `memory.history`
  - `memory.rollback`
  - `memory.expiry.cleanup`

Structured logs:

- operation, namespace, key, version, checksum, actor, and conflict details.

## Configuration

`application.yml` namespace: `vnova.memory.record`

Key properties:

- `enabled`
- `default-ttl-seconds`
- `min-ttl-seconds`
- `max-ttl-seconds`
- `cache-ttl-seconds`
- `cache-max-entries`
- `max-history-per-key`
- `expiry-scan-ms`
- `write-retry-attempts`
- `require-user-in-namespace`
- `encryption-key`
- `allowed-namespace-prefixes`
- `read-roles`
- `write-roles`

## Example

Create:

```http
POST /memory
Content-Type: application/json

{
  "service": "core-platform",
  "agent": "sales-assistant",
  "session": "sess-1001",
  "key": "cart-context",
  "value": {
    "productId": "sku-42",
    "quantity": 1
  },
  "ttlSeconds": 1800,
  "metadata": {
    "source": "conversation"
  },
  "idempotencyKey": "req-1001"
}
```

Update:

```http
PUT /memory/core-platform:sales-assistant:sess-1001/cart-context
Content-Type: application/json

{
  "expectedVersion": 1,
  "value": {
    "productId": "sku-42",
    "quantity": 2
  },
  "ttlSeconds": 1800
}
```
