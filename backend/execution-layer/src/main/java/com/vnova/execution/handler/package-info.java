/**
 * Handler Layer for Action Execution.
 * 
 * PACKAGE PURPOSE:
 * Provides isolated, single-responsibility handlers for each action type.
 * Each handler is completely independent and self-contained.
 * 
 * ARCHITECTURE:
 * 
 * ActionHandler Interface
 *     ↓ (implemented by)
 * AddToCartHandler
 * RemoveFromCartHandler
 * SearchProductsHandler
 * CheckoutHandler
 * 
 * HANDLER RESPONSIBILITIES:
 * - Declare what action they support
 * - Execute that action logic
 * - Return response
 * - Log their own execution
 * 
 * STRICT ISOLATION PRINCIPLES:
 * 
 * 1. SINGLE ACTION: Each handler handles exactly ONE ActionType
 *    - AddToCartHandler → ADD_TO_CART only
 *    - SearchProductsHandler → SEARCH_PRODUCTS only
 *    - No multi-action handlers
 * 
 * 2. COMPLETE INDEPENDENCE: Handlers MUST NOT call each other
 *    - NO: addToCartHandler.handle(request)
 *    - NO: Injecting other handlers as dependencies
 *    - YES: Independent execution of own logic
 * 
 * 3. NO SHARED STATE: Handlers MUST NOT use static/global variables
 *    - NO: static cache of products
 *    - NO: static request counter
 *    - NO: shared session state
 *    - YES: Session state passed via request/downstream services
 * 
 * 4. CONSTRUCTOR INJECTION ONLY: Dependencies injected via constructor
 *    - YES: private final SomeService service; constructor param
 *    - NO: @Autowired fields
 *    - NO: @Autowired setters
 * 
 * 5. STATELESS DESIGN: Handlers store NO request-specific data
 *    - NO: this.currentRequest = request
 *    - NO: this.userId = extractFromRequest()
 *    - YES: Use request parameter inside handle() method only
 * 
 * 6. INDEPENDENT TESTABILITY: Each handler can be tested alone
 *    - Constructor: public HandlerName(dependencies)
 *    - No hidden Spring configuration
 *    - No global state to reset
 * 
 * 7. ISOLATED LOGGING: Each handler logs its own execution
 *    - NOT: Centralized logging in dispatcher
 *    - YES: log.info("HandlerName: ...") in each handler
 * 
 * 8. NO WORKFLOWS: Handlers do NOT orchestrate across actions
 *    - NOT: AddToCartHandler calling CheckoutHandler
 *    - NOT: SearchProductsHandler triggering AddToCart
 *    - YES: Each handler completes independently
 *    - Note: Future workflow layer will handle orchestration
 * 
 * PACKAGE STRUCTURE:
 * 
 * handler/
 * ├── ActionHandler.java (interface - isolation contract)
 * ├── AddToCartHandler.java (one action)
 * ├── RemoveFromCartHandler.java (one action)
 * ├── SearchProductsHandler.java (one action)
 * └── CheckoutHandler.java (one action)
 * 
 * NOTE: All handlers in same package for cohesion
 * NOTE: No subpackages (keeps isolation visible)
 * 
 * FORBIDDEN PATTERNS:
 * ❌ Calling other handler methods
 * ❌ Static fields/variables
 * ❌ Static caches
 * ❌ Field-based @Autowired injection
 * ❌ Shared mutable state
 * ❌ Handler-to-handler imports
 * ❌ Multi-action logic in one handler
 * 
 * DEPENDENCY RULES:
 * ✓ Can depend on: Utility classes, adapters (future), request DTOs
 * ✗ Can NOT depend on: Other handlers, shared state classes
 * 
 * EVOLUTION PATH:
 * 1. Handler (TODAY): Isolated logic
 * 2. Service Layer: CartService, ProductService (LATER)
 * 3. Workflow Layer: Orchestrate across handlers (FUTURE)
 * 4. Event Layer: Publish events for cross-action workflows (FUTURE)
 * 
 * TESTING STRATEGY:
 * - Unit test each handler independently
 * - Mock only external dependencies (services, adapters)
 * - No Spring context needed for handler tests
 * - Each handler file has exactly ONE test file
 * 
 * Example Unit Test:
 * 
 * public class AddToCartHandlerTest {
 *     private AddToCartHandler handler = new AddToCartHandler();
 *     
 *     @Test
 *     public void testAddToCart() {
 *         // Arrange
 *         ActionExecutionRequest request = ...;
 *         
 *         // Act
 *         Object result = handler.handle(request);
 *         
 *         // Assert
 *         assertThat(result).containsEntry("success", true);
 *     }
 * }
 * 
 * INTEGRATION POINTS:
 * - Discovered by: DefaultActionDispatcher (via Spring)
 * - Called by: DefaultActionDispatcher.dispatch()
 * - Input from: CommerceController (via dispatcher)
 * - Dependencies: Service layer (injected via constructor)
 * 
 * MONITORING & DEBUGGING:
 * - Each handler logs its name: "AddToCartHandler: ..."
 * - Dispatcher logs routing: "Dispatcher: Routing to AddToCartHandler"
 * - Easy to trace execution path
 * - Easy to identify which handler failed
 * 
 * @see com.vnova.execution.handler.ActionHandler Interface definition
 * @see com.vnova.execution.action.DefaultActionDispatcher Handler discovery and routing
 */
package com.vnova.execution.handler;
