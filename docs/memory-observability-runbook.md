# Memory Observability Runbook

## Scope
This runbook covers Memory Observability for the core memory flows:
- `loadSnapshot` (read)
- `saveTurn` (write)
- `updateContext`
- `clearContext`
- `purgeSession`

## Metrics
Prometheus endpoint: `/actuator/prometheus`

Primary metrics:
- `vnova_memory_operations_total{operation,outcome}`
- `vnova_memory_context_entries{operation}`
- `vnova_memory_context_entries_current`
- `vnova_memory_event_publish_failures_total{operation}`
- `vnova_sessions_active_current`
- `vnova_sessions_expired_total`

Tag policy (safe tags only):
- Allowed: `operation`, `outcome`
- Not allowed: `tenantId`, `sessionId`, `userId`, raw request IDs

## Dashboard Queries
Use a 5-minute rate unless noted.

1. Memory operation throughput
```promql
sum by (operation) (rate(vnova_memory_operations_total[5m]))
```

2. Memory operation failure rate by operation
```promql
sum by (operation) (rate(vnova_memory_operations_total{outcome="failure"}[5m]))
/
sum by (operation) (rate(vnova_memory_operations_total[5m]))
```

3. Current context size (latest observed)
```promql
vnova_memory_context_entries_current
```

4. Context size trend (95th percentile over 30m)
```promql
histogram_quantile(0.95, sum(rate(vnova_memory_context_entries_bucket[30m])) by (le, operation))
```

5. Session growth trend
```promql
vnova_sessions_active_current
```

## Alert Recommendations
- High memory operation failure ratio
  - Trigger when failure ratio > 5% for 10 minutes.
- Event publish failures
  - Trigger when `increase(vnova_memory_event_publish_failures_total[10m]) > 0`.
- Rapid context growth
  - Trigger when `vnova_memory_context_entries_current` is above expected tenant baseline.
- Session growth anomaly
  - Trigger when active sessions grow unusually fast for your traffic profile.

Reference alert rules: `infra/monitoring/prometheus-memory-alerts.yml`.

## Validation Checklist
- `GET /actuator/prometheus` includes all `vnova_memory_*` metrics.
- Structured logs contain `[MEMORY]` entries with operation/outcome/correlation.
- Failure simulations increment `outcome="failure"` counters.
- Dashboards render trend data without high-cardinality tag explosion.

## Troubleshooting
1. Missing memory metrics:
   - Verify actuator exposure includes `prometheus`.
   - Confirm memory operations are being exercised.
2. Missing correlation IDs in memory events:
   - Ensure request pipelines set `requestId` in MDC, or verify session IDs are present.
3. Event publish failures increasing:
   - Check event backend availability and logging around `MemoryEventPublisher`.
4. Unexpected metric cardinality:
   - Confirm no custom labels include tenant/session/request identifiers.
