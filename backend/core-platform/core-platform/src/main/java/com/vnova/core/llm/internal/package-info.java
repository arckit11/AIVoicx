/**
 * Internal LLM wiring — <b>not part of the public platform API</b>.
 *
 * <p>
 * Classes in this package ({@code DefaultLLMService},
 * {@code LLMAdapterFactory}) are implementation details of the LLM
 * abstraction layer. Platform components <b>must</b> depend on
 * {@link com.vnova.contracts.llm.LLMService} only.
 * </p>
 *
 * <p>
 * Architectural rules enforced by {@code LLMArchitectureTest}:
 * </p>
 * <ul>
 * <li>No code outside {@code com.vnova.core.llm..} may import from this
 * package</li>
 * <li>No code outside {@code com.vnova.core.llm..} may import
 * {@code LLMAdapter}</li>
 * <li>No code outside {@code com.vnova.core.llm..} may import provider SDKs
 * directly</li>
 * </ul>
 */
package com.vnova.core.llm.internal;
