# VNova Core Platform: Standard API Error Codes

This document formally details the Standard API Error Code schema returned to the frontend across all VNova Core Platform API paths. 

All API failures will securely return an `ErrorResponse` HTTP body layout conforming to the envelope:
```json
{
  "status": "ERROR",
  "error": {
      "errorCode": "VALIDATION_ERROR",
      "message": "Meaningful human-readable localized detail...",
      "correlationId": "550e8400-e29b-41d4-a716-446655440000",
      "timestamp": "2026-04-07T12:00:00Z"
  }
}
```

## Matrix of System Error Codes

| Error Code | HTTP Status | Origin Controller / Subsystem | Standard Reasoning / Cause |
| :--- | :--- | :--- | :--- |
| `INVALID_ARGUMENT` | `400 Bad Request` | `@RestControllerAdvice` (Global) | Caller provided structurally invalid parameters. |
| `VALIDATION_ERROR` | `400 Bad Request` | `@RestControllerAdvice` (Global) | Caller entity failed JSON field validation requirements. |
| `INVALID_PARAMETER_TYPE` | `400 Bad Request` | `@RestControllerAdvice` (Global) | Provided input type could not be cast to expected REST mapping. |
| `MISSING_TENANT_CONTEXT` | `401 Unauthorized` | `SecurityExceptionHandler` | Route requires a Tenant ID, but neither Token nor Context yielded an active bound Tenant. |
| `TENANT_CONTEXT_MISSING` | `401 Unauthorized` | `SecurityExceptionHandler` | Attempt to execute specific backend operation completely outside a Tenant bound Thread. |
| `TENANT_ACCESS_DENIED` | `403 Forbidden` | `SecurityExceptionHandler` | Evaluated identity strictly prohibited from calling operations for target Tenant. |
| `TENANT_ACCESS_VIOLATION`| `403 Forbidden` | `SecurityExceptionHandler` | Token Identity attempted to traverse boundary isolation checks across a distinct unowned Tenant. |
| `INTERNAL_SERVER_ERROR` | `500 Server Error`| `@RestControllerAdvice` (Global) | Catch-all for unanticipated generic JVM / network faults that leaked out. |

## Request Core Context Correlation
To aid rapid debugging paths, every single response (Success or Fault) is tightly synchronized using `correlationId`. Developers should parse `error.correlationId` from responses and query indexing tools using `{ "correlationId" : "..." }`.
