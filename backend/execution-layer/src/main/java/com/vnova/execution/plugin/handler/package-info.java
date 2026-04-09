/**
 * Handler Layer for Action Execution.
 *
 * Provides isolated, single-responsibility handlers for each action type.
 * Each handler is completely independent and self-contained.
 *
 * ActionHandler Interface
 * - Defines handler contract
 * - Enforces strict isolation requirements
 *
 * HANDLERS:
 * - AddToCartHandler
 * - RemoveFromCartHandler
 * - SearchProductsHandler
 * - CheckoutHandler
 *
 * HANDLER RESPONSIBILITIES:
 * 1. SINGLE ACTION: Each handler handles exactly ONE ActionType
 *    - AddToCartHandler -> ADD_TO_CART only
 *    - SearchProductsHandler -> SEARCH_PRODUCTS only
 *    - No multi-action handlers
 *
 * 2. COMPLETE INDEPENDENCE: Handlers MUST NOT call each other
 *    - NO: addToCartHandler.handle(request)
 *    - NO: Injecting other handlers as dependencies
 *
 * 3. NO SHARED STATE: Handlers MUST NOT use static/global variables
 *
 * 4. CONSTRUCTOR INJECTION ONLY: Dependencies injected via constructor
 *    - NO: @Autowired fields
 *    - NO: @Autowired setters
 *
 * 5. STATELESS DESIGN: Handlers store NO request-specific data
 *
 * 6. INDEPENDENT TESTABILITY: Each handler can be tested alone
 *    - Constructor: public HandlerName(dependencies)
 *
 * 7. ISOLATED LOGGING: Each handler logs its own execution
 *    - NOT: Centralized logging in dispatcher
 *    - YES: log.info("HandlerName: ...") in each handler
 *
 * 8. NO WORKFLOWS: Handlers do NOT orchestrate across actions
 *    - NOT: AddToCartHandler calling CheckoutHandler
 *    - NOT: SearchProductsHandler triggering AddToCart
 *    - YES: Each handler completes independently
 *
 * PACKAGE STRUCTURE:
 * plugin/
 *   handler/
 *   dispatcher/
 *   controller/
 *
 * BAD PRACTICES (FORBIDDEN):
 * ❌ Calling other handler methods
 * ❌ Handler-to-handler imports
 * ❌ Multi-action logic in one handler
 * ❌ Field-based @Autowired injection
 *
 * ENFORCED BOUNDARIES:
 * - Can depend on: Stateless utilities, service adapters (future)
 * - Can NOT depend on: Other handlers, shared state classes
 *
 * @see com.vnova.execution.plugin.handler.ActionHandler Interface definition
 * @see com.vnova.execution.plugin.dispatcher.DefaultActionDispatcher Handler discovery and routing
 */
package com.vnova.execution.plugin.handler;
