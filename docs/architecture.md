# vNova Architecture

## Overview

vNova is a multi-module Maven project implementing an AI-powered conversational commerce platform. The system follows a clean separation of concerns across three main services:

## Architecture Layers

### 1. Core Platform (`:8081`)
The **control plane** — handles request routing, memory management, validation, and orchestration.
- **Database**: PostgreSQL for conversation memory persistence
- **Role**: Receives client requests, loads conversation context, delegates to AI + Execution layers

### 2. AI Platform (`:8082`)
The **reasoning layer** — stateless LLM-powered intent detection and action planning.
- **No database** — purely stateless
- **Role**: Takes user messages + memory context, produces structured action plans

### 3. Execution Layer (`:8083`)
The **deterministic execution engine** — performs actions like search, cart operations, checkout.
- **In-memory state** for now (product catalog, carts)
- **Role**: Executes actions planned by the AI layer

## Shared Modules

| Module | Purpose | Dependencies |
|--------|---------|-------------|
| `shared-contracts` | DTOs, enums, records | Pure Java (no Spring) |
| `shared-security` | Tenant/session context | Pure Java (no Spring) |
| `shared-observability` | Events & logging | Depends on `shared-contracts` |

## Request Flow

```
Client → Core Platform → [Validate → Load Memory → AI Platform → Execution Layer → Persist] → Response
```

## Ports

| Service | Port |
|---------|------|
| Core Platform | 8081 |
| AI Platform | 8082 |
| Execution Layer | 8083 |
| PostgreSQL | 5432 |
