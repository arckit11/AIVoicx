# Plugin Architecture Refactoring - Handler Discovery Pattern

**Date**: April 7, 2026  
**Status**: ✅ Complete  
**Pattern**: Switch-case → Map-based Dynamic Routing  

---

## Overview

Refactored the dispatcher from **switch-case routing** to **map-based dynamic handler discovery**. This enables a true plugin architecture where adding new actions requires **ONLY creating a new handler class** — the dispatcher remains unchanged.

---

## Architecture Change

### BEFORE: Switch-Case Routing
```java
// Old: Required dispatcher modification for each new action
@Autowired
public DefaultActionDispatcher(
    AddToCartHandler addToCartHandler,
    RemoveFromCartHandler removeFromCartHandler,
    SearchProductsHandler searchProductsHandler,
    CheckoutHandler checkoutHandler) { ... }

@Override
public ActionExecutionResponse dispatch(ActionExecutionRequest request) {
    switch (request.getAction()) {
        case ADD_TO_CART:
            result = addToCartHandler.handle(request);
            break;
        // ... more cases
        default:
            throw new UnsupportedActionException(...);
    }
}
```

**Problem**: 
- ❌ Adding new action = modify dispatcher
- ❌ Tight coupling between dispatcher and handlers
- ❌ More switch-case lines to maintain
- ❌ Risk of forgetting to add new case

---

### AFTER: Map-Based Handler Discovery
```java
// New: No handler-specific imports needed
private final Map<ActionType, ActionHandler> handlerMap;

@Autowired
public DefaultActionDispatcher(List<ActionHandler> handlers) {
    // Spring injects all ActionHandler beans
    this.handlerMap = handlers.stream()
        .collect(Collectors.toMap(
            ActionHandler::getSupportedAction,  // KEY: What each handler supports
            h -> h                              // VALUE: The handler itself
        ));
}

@Override
public ActionExecutionResponse dispatch(ActionExecutionRequest request) {
    ActionHandler handler = handlerMap.get(request.getAction());
    if (handler == null) {
        throw new UnsupportedActionException(...);
    }
    return handler.handle(request);
}
```

**Benefits**:
- ✅ Adding new action = just create new @Service handler
- ✅ Dispatcher NEVER changes
- ✅ Loose coupling between dispatcher and handlers
- ✅ Self-registering handlers
- ✅ Cleaner, more maintainable code

---

## Component Changes

### 1. ActionHandler Interface (UPDATED)

**File**: `com/vnova/execution/handler/ActionHandler.java`

**New Method Added**:
```java
ActionType getSupportedAction();
```

**Purpose**: 
- Each handler declares what action it handles
- Enables dispatcher to build routing map

**Changes**:
- ✅ Added `ActionType getSupportedAction()` method signature
- ✅ Added `import com.vnova.execution.action.ActionType`
- ✅ Updated javadoc to explain plugin architecture

---

### 2. Handler Classes (UPDATED)

All 4 handlers now:
1. Implement `getSupportedAction()` method
2. Return their corresponding ActionType
3. Remain "pluggable" and discoverable

#### AddToCartHandler
```java
@Override
public ActionType getSupportedAction() {
    return ActionType.ADD_TO_CART;
}
```

#### RemoveFromCartHandler
```java
@Override
public ActionType getSupportedAction() {
    return ActionType.REMOVE_FROM_CART;
}
```

#### SearchProductsHandler
```java
@Override
public ActionType getSupportedAction() {
    return ActionType.SEARCH_PRODUCTS;
}
```

#### CheckoutHandler
```java
@Override
public ActionType getSupportedAction() {
    return ActionType.CHECKOUT;
}
```

---

### 3. DefaultActionDispatcher (REFACTORED)

**File**: `com/vnova/execution/action/DefaultActionDispatcher.java`

#### Imports Changed
```java
// OLD (4 specific handler imports)
import com.vnova.execution.handler.AddToCartHandler;
import com.vnova.execution.handler.RemoveFromCartHandler;
// ...

// NEW (generic handler interface + utilities)
import java.util.List;
import java.util.stream.Collectors;
import com.vnova.execution.handler.ActionHandler;
```

#### Constructor Changed
```java
// OLD: Individual handler parameters
public DefaultActionDispatcher(
    AddToCartHandler addToCartHandler,
    RemoveFromCartHandler removeFromCartHandler,
    SearchProductsHandler searchProductsHandler,
    CheckoutHandler checkoutHandler) { ... }

// NEW: Inject all handlers, build map
public DefaultActionDispatcher(List<ActionHandler> handlers) {
    this.handlerMap = handlers.stream()
        .collect(Collectors.toMap(
            ActionHandler::getSupportedAction,
            h -> h,
            (existing, duplicate) -> {
                log.error("Duplicate handler for action: {}", 
                    existing.getSupportedAction());
                throw new IllegalStateException("Duplicate ActionHandler found");
            }
        ));
    log.info("ActionDispatcher initialized with {} handlers: {}", 
        handlerMap.size(), handlerMap.keySet());
}
```

**Key Features**:
- ✅ Injects `List<ActionHandler>` (Spring finds all beans)
- ✅ Builds map at startup: `ActionType → Handler`
- ✅ Detects duplicates (two handlers for same action)
- ✅ Logs initialization with handler count and types

#### Dispatch Method Changed
```java
// OLD: Switch-case routing
switch (request.getAction()) {
    case ADD_TO_CART:
        result = addToCartHandler.handle(request);
        break;
    // ... more cases
    default:
        throw new UnsupportedActionException(...);
}

// NEW: Map-based lookup
ActionHandler handler = handlerMap.get(request.getAction());
if (handler == null) {
    throw new UnsupportedActionException(...);
}
result = handler.handle(request);
```

**Key Features**:
- ✅ Null check on action (fail-fast)
- ✅ Map lookup (O(1) performance)
- ✅ Throws on handler not found
- ✅ Logs handler class name for debugging
- ✅ Wraps handler result in response

---

## Plugin Architecture Flow

```
Spring Component Scan
    ↓
Discovers @Service classes implementing ActionHandler:
  - AddToCartHandler
  - RemoveFromCartHandler
  - SearchProductsHandler
  - CheckoutHandler
    ↓
DefaultActionDispatcher Constructor:
  - Receives List<ActionHandler>
  - Each handler.getSupportedAction() → ActionType
  - Builds Map<ActionType, ActionHandler>
  - Detects duplicate mappings (safety)
    ↓
HTTP Request Arrives
  - Dispatcher.dispatch(request)
  - Lookup: actionType → handler from map
  - Invoke: handler.handle(request)
  - Response: wrapResult(result)
    ↓
HTTP Response Sent
```

---

## Adding a New Action (Future)

**Before** (Switch-case):
1. Create new Handler class
2. Inject into Dispatcher constructor
3. Add switch case
4. Import handler in Dispatcher
5. Test dispatcher still compiles

**Now** (Map-based):
1. Create new Handler class (only this step!)
```java
@Service
@Slf4j
public class NewActionHandler implements ActionHandler {
    @Override
    public ActionType getSupportedAction() {
        return ActionType.NEW_ACTION;  // New enum value
    }
    
    @Override
    public Object handle(ActionExecutionRequest request) throws Exception {
        // Implementation
    }
}
```

**Done!** The dispatcher:
- ✅ Auto-discovers the new handler via Spring
- ✅ Automatically adds to routing map
- ✅ No changes needed to dispatcher

---

## Files Modified

### Created: 0
- All handler and dispatcher logic already existed

### Updated: 5
1. **ActionHandler.java**
   - Added `ActionType getSupportedAction()` method
   - Added ActionType import
   - Updated documentation

2. **AddToCartHandler.java**
   - Added ActionType import
   - Implemented `getSupportedAction()` returning `ActionType.ADD_TO_CART`

3. **RemoveFromCartHandler.java**
   - Added ActionType import
   - Implemented `getSupportedAction()` returning `ActionType.REMOVE_FROM_CART`

4. **SearchProductsHandler.java**
   - Added ActionType import
   - Implemented `getSupportedAction()` returning `ActionType.SEARCH_PRODUCTS`

5. **CheckoutHandler.java**
   - Added ActionType import
   - Implemented `getSupportedAction()` returning `ActionType.CHECKOUT`

6. **DefaultActionDispatcher.java**
   - Removed specific handler imports (AddToCartHandler, etc.)
   - Changed to generic `List<ActionHandler>` injection
   - Replaced switch-case with map-based routing
   - Added handler discovery at startup
   - Added duplicate detection
   - Improved logging

---

## Design Principles Maintained

✅ **ROUTING ONLY**: Dispatcher contains only routing logic  
✅ **NO BUSINESS LOGIC**: Handlers handle, dispatcher routes  
✅ **FAIL-FAST**: Unknown actions throw immediately  
✅ **TYPE-SAFE**: Uses ActionType enum  
✅ **LOGGED**: All decisions logged with context  
✅ **TESTABLE**: Easy to mock handlers  
✅ **CLEAN SEPARATION**: Handler discovery ≠ routing ≠ business logic  

---

## Design Principles ENHANCED

✅ **PLUGIN ARCHITECTURE**: True self-registering handlers  
✅ **EXTENSIBILITY**: Zero-coupling new handlers to dispatcher  
✅ **SCALABILITY**: Supports unlimited handlers  
✅ **MAINTAINABILITY**: No switch-case to modify  
✅ **SAFETY**: Detects duplicate handler mappings  

---

## Startup Initialization Log Example

```
2026-04-07 16:35:42.123 INFO ActionDispatcher initialized with 4 handlers: [SEARCH_PRODUCTS, ADD_TO_CART, REMOVE_FROM_CART, CHECKOUT]
```

---

## Runtime Dispatch Log Example

```
2026-04-07 16:35:50.456 INFO Dispatcher: Routing action ADD_TO_CART to handler AddToCartHandler for session: SESSION-123
2026-04-07 16:35:50.457 INFO AddToCartHandler: Processing ADD_TO_CART action for session: SESSION-123
2026-04-07 16:35:50.458 INFO Dispatcher: Action ADD_TO_CART completed successfully for session: SESSION-123
```

---

## Error Handling Scenarios

### Scenario 1: Null Action
```
Request: action = null
Handler: Not found in map
Result: UnsupportedActionException("Action is null - unsupported or invalid")
Response: 400 BAD_REQUEST with error code UNSUPPORTED_ACTION
```

### Scenario 2: Unknown Action (Cannot happen at HTTP level due to enum deserialization)
```
Request: action = "INVALID_ACTION"
Handler: Rejected at JSON deserialization (enum level)
Result: 400 validation error before dispatcher is called
```

### Scenario 3: Not in Routing Map (Future extensibility scenario)
```
Request: action = FUTURE_ACTION (if added to enum but no handler created yet)
Handler: Not found in map
Result: UnsupportedActionException("Unsupported action: FUTURE_ACTION")
Response: 400 BAD_REQUEST with error code UNSUPPORTED_ACTION
```

---

## Performance Characteristics

| Operation | Complexity | Notes |
|-----------|-----------|-------|
| Map construction (startup) | O(n) | n = number of handlers |
| Handler lookup (per request) | O(1) | HashMap lookup |
| vs. Switch-case | O(1) | Same performance but cleaner code |

**Overhead**: Negligible (handlers are stateless beans, map is built once at startup)

---

## Future Enhancements Enabled

This architecture enables:

1. **Dynamic Handler Registration**
   - Hot-patch new handlers at runtime
   - Unload handlers without restart

2. **Handler Middleware**
   - Pre-handlers (validation, auth)
   - Post-handlers (response transformation)

3. **Handler Priorities**
   - Custom ordering of handlers
   - Handler chaining

4. **Handler Metrics**
   - Per-handler performance tracking
   - Success/failure rates per action

5. **Handler Configuration**
   - Runtime configuration per handler
   - Feature flags per action

---

## Deployment Impact

✅ **Zero Breaking Changes**: Existing APIs unchanged  
✅ **Fully Backward Compatible**: All requests work as before  
✅ **Improved Maintainability**: Easier to add new actions  
✅ **No Performance Degradation**: Same or faster (O(1) map lookup)  
✅ **Better Code Organization**: Handlers are truly isolated  

---

## Summary

### What Changed
- Dispatcher: Switch-case → Map-based routing
- Handlers: Added `getSupportedAction()` method
- Discovery: Spring auto-discovers all ActionHandler beans
- Mapping: Built at startup, reused for all requests

### Why It Matters
- **Extensibility**: Adding actions no longer requires dispatcher changes
- **Scalability**: Unlimited handlers without dispatcher modification
- **Maintainability**: Cleaner, more Pythonic (data-driven) routing
- **Safety**: Duplicate detection at startup catches config errors early

### What Stays the Same
- Request validation (same)
- Error handling (same)
- Response wrapping (same)
- Handler execution (same)
- Business logic location (handlers, not dispatcher)

---

## Success Criteria

✅ ActionHandler interface has `getSupportedAction()` method  
✅ All 4 handlers implement `getSupportedAction()`  
✅ DefaultActionDispatcher uses `Map<ActionType, ActionHandler>`  
✅ No switch-case statements in dispatcher  
✅ Handlers injected as `List<ActionHandler>`  
✅ Map built from handlers at startup  
✅ Duplicate handlers detected at startup  
✅ All logging includes handler class names  
✅ No business logic added to dispatcher  
✅ Code compiles successfully  
