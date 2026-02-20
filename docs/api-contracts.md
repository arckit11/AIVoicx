# API Contracts

## Core Platform API (`:8081`)

### POST `/api/v1/conversation`
Send a user message and receive an AI-powered response with actions.

**Request:**
```json
{
  "sessionId": "uuid",
  "tenantId": "tenant-001",
  "userMessage": "Show me running shoes",
  "metadata": {}
}
```

**Response:**
```json
{
  "sessionId": "uuid",
  "assistantMessage": "Here are some running shoes for you!",
  "actionType": "SEARCH_PRODUCT",
  "actionPayload": {
    "query": "running shoes",
    "products": [...]
  },
  "success": true
}
```

### GET `/api/v1/health`
Health check endpoint.

---

## AI Platform API (`:8082`)

### POST `/api/v1/ai/reason`
Reason about a user message and produce an action plan.

**Request:**
```json
{
  "userMessage": "Add the smartwatch to my cart",
  "memory": { ... }
}
```

**Response:**
```json
{
  "message": "I'll add the smartwatch to your cart!",
  "actionType": "ADD_TO_CART",
  "actionPayload": { "productId": "P005", "quantity": 1 },
  "suggestedFollowUps": ["Would you like to checkout?"],
  "confidence": 0.95
}
```

---

## Execution Layer API (`:8083`)

### POST `/api/v1/execute`
Execute a deterministic action.

**Request:**
```json
{
  "sessionId": "uuid",
  "actionType": "ADD_TO_CART",
  "payload": { "productId": "P005", "quantity": 1 }
}
```

**Response:**
```json
{
  "success": true,
  "message": "Added to cart",
  "data": { "cartSize": 1 }
}
```

---

## Action Types

| ActionType | Description |
|------------|-------------|
| `SEARCH_PRODUCT` | Search the product catalog |
| `ADD_TO_CART` | Add a product to cart |
| `REMOVE_FROM_CART` | Remove a product from cart |
| `VIEW_CART` | View cart contents |
| `CHECKOUT` | Complete the purchase |
| `NAVIGATE` | Navigate to a page |
| `UNKNOWN` | Unrecognized action |
