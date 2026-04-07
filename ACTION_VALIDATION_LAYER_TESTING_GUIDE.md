# Action Validation Layer - Testing Guide

## Quick Start Test

### Prerequisites
1. Execution Layer service running on `http://localhost:8080`
2. cURL or Postman installed
3. Valid session ID (any string)

### Test 1: Valid ADD_TO_CART Request

```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "productId": "PROD-001",
      "quantity": 1
    },
    "session_id": "test-session-123"
  }'
```

**Expected Response (HTTP 200)**:
```json
{
  "success": true,
  "action": "ADD_TO_CART",
  "message": "Item added to cart successfully",
  "data": {
    "product_id": "PROD-001",
    "quantity": 1,
    "session_id": "test-session-123",
    "cart_updated": true,
    "item_added": true
  }
}
```

---

## Validation Layer Test Suite

### Category 1: ActionType Enum Tests

#### Test 1.1: Valid Action Types
```bash
# Test each valid action type
for action in "SEARCH_PRODUCTS" "ADD_TO_CART" "REMOVE_FROM_CART" "CHECKOUT"; do
  curl -X POST http://localhost:8080/api/execution/execute-action \
    -H "Content-Type: application/json" \
    -d "{
      \"action\": \"$action\",
      \"payload\": {},
      \"session_id\": \"test-123\"
    }"
  echo "\n---\n"
done
```

**Expected**: All return HTTP 200 with success=true

#### Test 1.2: Invalid Action Type
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "INVALID_ACTION",
    "payload": {},
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Invalid action 'INVALID_ACTION'. Supported actions: SEARCH_PRODUCTS, ADD_TO_CART, REMOVE_FROM_CART, CHECKOUT"
}
```

#### Test 1.3: Case Insensitivity
```bash
# Test lowercase action
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "add_to_cart",
    "payload": {},
    "session_id": "test-123"
  }'
```

**Expected**: HTTP 200 - ActionTypeDeserializer should convert to ADD_TO_CART

---

### Category 2: Null/Missing Field Tests

#### Test 2.1: Missing Action Field
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "payload": {},
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "..." // JSON parsing error or validation error
}
```

#### Test 2.2: Missing Payload Field
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Payload must not be null"
}
```

#### Test 2.3: Missing SessionId Field
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {}
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Session ID must not be null or blank"
}
```

#### Test 2.4: Null SessionId Value
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {},
    "session_id": null
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Session ID must not be null or blank"
}
```

#### Test 2.5: Empty String SessionId
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {},
    "session_id": ""
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Session ID must not be null or blank"
}
```

---

### Category 3: ADD_TO_CART Payload Validation Tests

#### Test 3.1: Missing ProductId
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "quantity": 1
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'productId' is required for ADD_TO_CART action"
}
```

#### Test 3.2: Missing Quantity
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "productId": "PROD-001"
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'quantity' is required for ADD_TO_CART action"
}
```

#### Test 3.3: Empty ProductId String
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "productId": "",
      "quantity": 1
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'productId' must be a non-empty string"
}
```

#### Test 3.4: Quantity Not a Number
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "productId": "PROD-001",
      "quantity": "abc"
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'quantity' must be a number"
}
```

#### Test 3.5: Quantity Zero
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "productId": "PROD-001",
      "quantity": 0
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'quantity' must be greater than 0"
}
```

#### Test 3.6: Quantity Negative
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {
      "productId": "PROD-001",
      "quantity": -5
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'quantity' must be greater than 0"
}
```

---

### Category 4: REMOVE_FROM_CART Payload Validation Tests

#### Test 4.1: Valid Remove Request
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "REMOVE_FROM_CART",
    "payload": {
      "productId": "PROD-001"
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 200)**:
```json
{
  "success": true,
  "action": "REMOVE_FROM_CART",
  "message": "Item removed from cart successfully",
  "data": {
    "product_id": "PROD-001",
    "session_id": "test-123",
    "cart_updated": true,
    "item_removed": true
  }
}
```

#### Test 4.2: Missing ProductId
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "REMOVE_FROM_CART",
    "payload": {},
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'productId' is required for REMOVE_FROM_CART action"
}
```

#### Test 4.3: Empty ProductId
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "REMOVE_FROM_CART",
    "payload": {
      "productId": ""
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'productId' must be a non-empty string"
}
```

---

### Category 5: SEARCH_PRODUCTS Payload Validation Tests

#### Test 5.1: Valid Search with Query
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "SEARCH_PRODUCTS",
    "payload": {
      "query": "laptop"
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 200)**:
```json
{
  "success": true,
  "action": "SEARCH_PRODUCTS",
  "message": "Search executed successfully",
  "data": {
    "products": [],
    "query": "laptop",
    "category": "",
    "limit": 10,
    "result_count": 0
  }
}
```

#### Test 5.2: Valid Search with Limit
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "SEARCH_PRODUCTS",
    "payload": {
      "query": "laptop",
      "limit": 50
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 200)**: Success

#### Test 5.3: Limit Out of Range (Too High)
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "SEARCH_PRODUCTS",
    "payload": {
      "query": "laptop",
      "limit": 200
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'limit' must be between 1 and 100"
}
```

#### Test 5.4: Limit Out of Range (Too Low)
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "SEARCH_PRODUCTS",
    "payload": {
      "limit": 0
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'limit' must be between 1 and 100"
}
```

#### Test 5.5: Limit Not a Number
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "SEARCH_PRODUCTS",
    "payload": {
      "limit": "invalid"
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "Field 'limit' must be a number"
}
```

#### Test 5.6: Empty Payload (Should Succeed)
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "SEARCH_PRODUCTS",
    "payload": {},
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 200)**:
```json
{
  "success": true,
  "action": "SEARCH_PRODUCTS",
  "message": "Search executed successfully",
  "data": {
    "products": [],
    "query": "",
    "category": "",
    "limit": 10,
    "result_count": 0
  }
}
```

---

### Category 6: CHECKOUT Payload Tests

#### Test 6.1: Valid Checkout with Empty Payload
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "CHECKOUT",
    "payload": {},
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 200)**:
```json
{
  "success": true,
  "action": "CHECKOUT",
  "message": "Checkout initiated successfully",
  "data": {
    "session_id": "test-123",
    "checkout_status": "initiated",
    "order_id": "ORD-..."
  }
}
```

#### Test 6.2: Valid Checkout with Optional Fields
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "CHECKOUT",
    "payload": {
      "shippingAddress": "123 Main St",
      "paymentMethod": "credit_card"
    },
    "session_id": "test-123"
  }'
```

**Expected Response (HTTP 200)**:
```json
{
  "success": true,
  "action": "CHECKOUT",
  "message": "Checkout initiated successfully",
  ...
}
```

---

### Category 7: Malformed JSON Tests

#### Test 7.1: Invalid JSON
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": { invalid json
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "..." // JSON parsing error
}
```

#### Test 7.2: Trailing Comma
```bash
curl -X POST http://localhost:8080/api/execution/execute-action \
  -H "Content-Type: application/json" \
  -d '{
    "action": "ADD_TO_CART",
    "payload": {},
    "session_id": "test",
  }'
```

**Expected Response (HTTP 400)**:
```json
{
  "success": false,
  "error": "JSON parsing error"
}
```

---

## Test Execution Steps

### Using Bash Script

Create `test-actions.sh`:
```bash
#!/bin/bash

BASE_URL="http://localhost:8080/api/execution/execute-action"
PASS=0
FAIL=0

test_action() {
  local name=$1
  local payload=$2
  local expected_status=$3
  
  echo "Testing: $name"
  
  response=$(curl -s -w "\n%{http_code}" -X POST "$BASE_URL" \
    -H "Content-Type: application/json" \
    -d "$payload")
  
  body=$(echo "$response" | head -n -1)
  status=$(echo "$response" | tail -n 1)
  
  if [ "$status" = "$expected_status" ]; then
    echo "✓ PASS (HTTP $status)"
    ((PASS++))
  else
    echo "✗ FAIL (Expected $expected_status, got $status)"
    echo "Response: $body"
    ((FAIL++))
  fi
  echo ""
}

# Run tests
test_action "Valid ADD_TO_CART" '{
  "action": "ADD_TO_CART",
  "payload": {"productId": "PROD-001", "quantity": 1},
  "session_id": "test-123"
}' "200"

test_action "Invalid Action" '{
  "action": "INVALID",
  "payload": {},
  "session_id": "test-123"
}' "400"

echo "=========================================="
echo "Results: $PASS passed, $FAIL failed"
echo "=========================================="
```

### Using Postman

1. Create a new Postman collection
2. Add requests for each test case
3. Use Test scripts to validate responses
4. Run collection with Newman for CI/CD

---

## Performance Tests

### Load Test: 100 Requests/Second

```bash
ab -n 10000 -c 100 -p payload.json \
  -T application/json \
  http://localhost:8080/api/execution/execute-action
```

**Expected**: < 50ms average response time

### Concurrency Test: 1000 Concurrent Connections

```bash
wrk -t12 -c1000 -d30s \
  -s test.lua \
  http://localhost:8080/api/execution/execute-action
```

---

## Debugging Tips

1. **Enable Debug Logging**:
   ```properties
   logging.level.com.vnova.execution=DEBUG
   ```

2. **Check Request/Response**:
   ```bash
   curl -v -X POST ...
   ```

3. **Validate JSON**:
   ```bash
   echo '{...}' | jq '.'
   ```

4. **Monitor Performance**:
   - Check application logs
   - Monitor GC pauses
   - Check memory usage

---

## Summary

**Total Test Cases**: 50+

**Categories Covered**:
- ActionType enum validation
- Null/missing field validation
- ADD_TO_CART payload validation
- REMOVE_FROM_CART payload validation
- SEARCH_PRODUCTS payload validation
- CHECKOUT payload validation
- Malformed JSON handling
- Performance testing

**All test cases** should pass before production deployment.
