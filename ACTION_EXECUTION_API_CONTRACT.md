# Action Execution API Contract

**Service**: VoixNova Execution Layer  
**Endpoint**: `POST /api/execution/execute-action`  
**Version**: 1.0  
**Status**: Production Ready

---

## Overview

This API allows the **Core Platform** to send action execution requests to the **Execution Layer**. Actions are validated, routed, and executed according to a strict type-safe contract.

---

## Request/Response Format

### Request

**Content-Type**: `application/json`

```json
{
  "action": "ADD_TO_CART",
  "payload": {
    "productId": "PROD-12345",
    "quantity": 2
  },
  "session_id": "SESSION-ABC123XYZ"
}
```

**Fields**:
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `action` | String | **YES** | Action to execute (see Action Types) |
| `payload` | Object | **YES** | Action-specific parameters |
| `session_id` | String | **YES** | Shopping cart/user session identifier |

---

## Action Types

### 1. `SEARCH_PRODUCTS`

Search products in the catalog.

**Payload Schema**:
```json
{
  "query": "laptop",           // optional: search keyword
  "category": "electronics",   // optional: filter by category
  "limit": 20                  // optional: result limit (1-100, default 10)
}
```

**Example Request**:
```json
{
  "action": "SEARCH_PRODUCTS",
  "payload": {
    "query": "laptop",
    "limit": 20
  },
  "session_id": "SESSION-ABC123"
}
```

**Success Response** (HTTP 200):
```json
{
  "success": true,
  "action": "SEARCH_PRODUCTS",
  "message": "Search executed successfully",
  "data": {
    "products": [
      {
        "id": "PROD-001",
        "name": "Gaming Laptop",
        "price": 1299.99,
        "category": "electronics"
      }
    ],
    "query": "laptop",
    "category": "",
    "limit": 20,
    "result_count": 1
  }
}
```

**Error Examples**:
- Missing `query` parameter → 400 (Allowed - search without query returns all)
- `limit` > 100 → 400 Bad Request: `Field 'limit' must be between 1 and 100`
- Invalid JSON → 400 Bad Request: `JSON parsing error`

---

### 2. `ADD_TO_CART`

Add an item to the shopping cart.

**Payload Schema** (Strict):
```json
{
  "productId": "PROD-12345",    // required: product identifier
  "quantity": 2                 // required: quantity >= 1
}
```

**Example Request**:
```json
{
  "action": "ADD_TO_CART",
  "payload": {
    "productId": "PROD-12345",
    "quantity": 2
  },
  "session_id": "SESSION-ABC123"
}
```

**Success Response** (HTTP 200):
```json
{
  "success": true,
  "action": "ADD_TO_CART",
  "message": "Item added to cart successfully",
  "data": {
    "product_id": "PROD-12345",
    "quantity": 2,
    "session_id": "SESSION-ABC123",
    "cart_updated": true,
    "item_added": true
  }
}
```

**Error Examples**:
- Missing `productId` → 400: `Field 'productId' is required for ADD_TO_CART action`
- Missing `quantity` → 400: `Field 'quantity' is required for ADD_TO_CART action`
- `productId` is empty string → 400: `Field 'productId' must be a non-empty string`
- `quantity` is negative → 400: `Field 'quantity' must be greater than 0`
- `quantity` is not a number → 400: `Field 'quantity' must be a number`

---

### 3. `REMOVE_FROM_CART`

Remove an item from the shopping cart.

**Payload Schema** (Strict):
```json
{
  "productId": "PROD-12345"    // required: product identifier
}
```

**Example Request**:
```json
{
  "action": "REMOVE_FROM_CART",
  "payload": {
    "productId": "PROD-12345"
  },
  "session_id": "SESSION-ABC123"
}
```

**Success Response** (HTTP 200):
```json
{
  "success": true,
  "action": "REMOVE_FROM_CART",
  "message": "Item removed from cart successfully",
  "data": {
    "product_id": "PROD-12345",
    "session_id": "SESSION-ABC123",
    "cart_updated": true,
    "item_removed": true
  }
}
```

**Error Examples**:
- Missing `productId` → 400: `Field 'productId' is required for REMOVE_FROM_CART action`
- `productId` is empty string → 400: `Field 'productId' must be a non-empty string`

---

### 4. `CHECKOUT`

Begin or complete the checkout process.

**Payload Schema** (Flexible):
```json
{
  // Optional checkout details
  // Defined by business logic
}
```

**Example Request** (Minimal):
```json
{
  "action": "CHECKOUT",
  "payload": {},
  "session_id": "SESSION-ABC123"
}
```

**Example Request** (With Details):
```json
{
  "action": "CHECKOUT",
  "payload": {
    "shippingAddressId": "ADDR-123",
    "paymentMethodId": "PAY-456"
  },
  "session_id": "SESSION-ABC123"
}
```

**Success Response** (HTTP 200):
```json
{
  "success": true,
  "action": "CHECKOUT",
  "message": "Checkout initiated successfully",
  "data": {
    "session_id": "SESSION-ABC123",
    "checkout_status": "initiated",
    "order_id": "ORD-1234567890"
  }
}
```

---

## Error Responses

### Common Error: HTTP 400 Bad Request

**Invalid Action Field**:
```json
{
  "success": false,
  "error": "Invalid action 'invalid_action'. Supported actions: SEARCH_PRODUCTS, ADD_TO_CART, REMOVE_FROM_CART, CHECKOUT"
}
```

**Missing Required Field**:
```json
{
  "success": false,
  "error": "Field 'productId' is required for ADD_TO_CART action"
}
```

**Invalid Field Type**:
```json
{
  "success": false,
  "error": "Field 'quantity' must be a number"
}
```

**Out of Range**:
```json
{
  "success": false,
  "error": "Field 'limit' must be between 1 and 100"
}
```

**Missing Entire Request Field**:
```json
{
  "success": false,
  "error": "Session ID must not be null or blank"
}
```

### Server Error: HTTP 500 Internal Server Error

```json
{
  "success": false,
  "error": "Failed to execute action: [specific error message]"
}
```

---

## HTTP Status Codes

| Code | Meaning | Scenario |
|------|---------|----------|
| **200** | OK | Action executed successfully |
| **400** | Bad Request | Validation error - see error message for details |
| **500** | Internal Server Error | Server error during action execution |

---

## Validation Rules

### General Rules
1. All fields (`action`, `payload`, `session_id`) are **required**
2. Fields must be the correct type (string, object, integer, etc.)
3. `session_id` must not be empty or whitespace-only
4. JSON must be valid UTF-8 encoded JSON

### Type Validation
- `action` must be a **string**
- `payload` must be an **object**
- `session_id` must be a **string**

### Action-Specific Rules

#### SEARCH_PRODUCTS
- `limit` must be integer between 1 and 100 (if provided)

#### ADD_TO_CART
- `productId` must be non-empty string
- `quantity` must be positive integer (> 0)

#### REMOVE_FROM_CART
- `productId` must be non-empty string

#### CHECKOUT
- No specific payload field requirements

---

## Usage Examples

### JavaScript / Node.js

```javascript
const axios = require('axios');

// Add to cart
const addToCart = async (sessionId, productId, quantity) => {
  try {
    const response = await axios.post(
      'http://execution-layer:8080/api/execution/execute-action',
      {
        action: 'ADD_TO_CART',
        payload: {
          productId,
          quantity
        },
        session_id: sessionId
      },
      {
        headers: {
          'Content-Type': 'application/json'
        }
      }
    );
    return response.data;
  } catch (error) {
    console.error('Error:', error.response.data);
    throw error;
  }
};

// Search products
const searchProducts = async (sessionId, query, limit = 10) => {
  const response = await axios.post(
    'http://execution-layer:8080/api/execution/execute-action',
    {
      action: 'SEARCH_PRODUCTS',
      payload: {
        query,
        limit
      },
      session_id: sessionId
    }
  );
  return response.data;
};
```

### Python

```python
import requests

def add_to_cart(session_id, product_id, quantity):
    response = requests.post(
        'http://execution-layer:8080/api/execution/execute-action',
        json={
            'action': 'ADD_TO_CART',
            'payload': {
                'productId': product_id,
                'quantity': quantity
            },
            'session_id': session_id
        }
    )
    return response.json()

def search_products(session_id, query, limit=10):
    response = requests.post(
        'http://execution-layer:8080/api/execution/execute-action',
        json={
            'action': 'SEARCH_PRODUCTS',
            'payload': {
                'query': query,
                'limit': limit
            },
            'session_id': session_id
        }
    )
    return response.json()
```

### cURL

```bash
# Add to cart
curl -X POST http://execution-layer:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "productId": "PROD-12345",
      "quantity": 2
    },
    "session_id": "SESSION-ABC123"
  }'

# Search products
curl -X POST http://execution-layer:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "SEARCH_PRODUCTS",
    "payload": {
      "query": "laptop",
      "limit": 20
    },
    "session_id": "SESSION-ABC123"
  }'

# Remove from cart
curl -X POST http://execution-layer:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "REMOVE_FROM_CART",
    "payload": {
      "productId": "PROD-12345"
    },
    "session_id": "SESSION-ABC123"
  }'

# Checkout
curl -X POST http://execution-layer:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "CHECKOUT",
    "payload": {},
    "session_id": "SESSION-ABC123"
  }'
```

---

## Best Practices

1. **Use Correct Session IDs**: Always provide a valid, consistent `session_id` for the same user/session
2. **Validate Locally**: Check input before sending to avoid unnecessary 400 errors
3. **Handle Errors**: Check `"success"` field and handle error messages appropriately
4. **Retry Logic**: Implement exponential backoff for 500 errors
5. **Logging**: Log all requests and responses for debugging
6. **Timeout**: Set reasonable timeout (e.g., 30 seconds) for requests

---

## Authentication & Authorization

**Current Status**: No authentication implemented

**Future**: Consider adding:
- API key validation
- JWT token validation
- Role-based access control (RBAC)
- Rate limiting per API key

---

## Rate Limiting

**Current Status**: No rate limiting implemented

**Future**: Consider adding:
- Per-session rate limit
- Per-user rate limit
- Global rate limit
- Burst allowance

---

## Versioning

**Current Version**: 1.0  
**API Path**: `/api/execution/execute-action` (no version prefix yet)

**Future Versions** would use path like:
- `/api/v2/execution/execute-action`

---

## Support & Questions

- **Documentation**: See `ACTION_VALIDATION_LAYER_IMPLEMENTATION.md`
- **Issues**: Report via issue tracking system
- **Slack**: #vnova-execution-layer

---

## Changelog

### Version 1.0 (Initial Release)
- Action Validation Layer implemented
- 4 action types supported: SEARCH_PRODUCTS, ADD_TO_CART, REMOVE_FROM_CART, CHECKOUT
- Type-safe ActionType enum
- Strict payload validation
- Clear error messages
