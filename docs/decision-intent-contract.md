# Decision Intent Contract (AI -> Core)

## Purpose

Core is a deterministic orchestration layer. It must not perform reasoning or natural-language parsing.
Therefore, the AI Platform must return structured intent payloads that Core can validate, normalize, and route deterministically.

## Wire Payload

Core consumes the structured intent payload model:

- `com.vnova.contracts.decision.intent.IntentPayload`

JSON shape (example):

```json
{
  "intentName": "product.search",
  "confidence": 0.82,
  "entities": {
    "query": "running shoes",
    "filters": { "brand": ["nike"] }
  }
}
```

### Fields

1. `intentName` (string, required)
   - Canonical structured intent identifier produced by the AI Platform.
   - Mapped to `SupportedIntent` via `SupportedIntent.fromIntentName(...)`.

2. `confidence` (number, required)
   - A numeric confidence score in the range **0.0 to 1.0 (inclusive)**.
   - Core treats missing/invalid/out-of-range values as contract violations.

3. `entities` (object/map, optional)
   - Key-value map of extracted entities.
   - Values may be primitives, arrays/lists, or nested objects/maps.
   - Core validates entities as a bounded JSON-safe structure and then normalizes it into an immutable deterministic form.

## Core Validation (Contract Enforcement)

Validation runs before normalization/routing and rejects malformed payloads:

- `core-platform/src/main/java/com/vnova/core/decision/intent/IntentValidationService.java`
  - Requires `intentName` to be present and non-blank.
  - Requires `confidence` to be present and finite and within `0.0..1.0`.
  - Requires `intentName` to map to a supported intent enum (no dynamic intents).
  - Requires `entities` to be a valid bounded key-value structure.

## Decision Pipeline Usage of Confidence

Confidence is carried through the deterministic pipeline:

1. Parsed form (routing-ready inputs):
   - `core-platform/src/main/java/com/vnova/core/decision/intent/ParsedIntent.java`

2. Normalized internal model:
   - `core-platform/src/main/java/com/vnova/core/decision/intent/NormalizedIntent.java`
   - Contains `action` (enum), `payload` (map), `confidence`, and `interpretedAt` timestamp.

3. Observability events:
   - `core-platform/src/main/java/com/vnova/core/decision/intent/event/IntentInterpretedEvent.java`
   - `core-platform/src/main/java/com/vnova/core/decision/intent/event/AmbiguousIntentDetectedEvent.java`

4. Ambiguity detection:
   - `core-platform/src/main/java/com/vnova/core/decision/intent/ambiguity/IntentAmbiguityDetector.java`
   - Confidence thresholds are deterministic and configurable via `vnova.decision.ambiguity.*`.

## Non-Goals

- Core does not infer intents or entities from natural language.
- Core does not “fix” malformed payloads; it rejects them (controlled exception).
