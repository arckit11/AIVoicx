/**
 * LLM abstraction layer — vendor-agnostic AI model access.
 *
 * <h3>Public API</h3>
 * <ul>
 * <li>{@link com.vnova.contracts.llm.LLMService} — the <b>only</b>
 * interface platform components should inject</li>
 * <li>{@link com.vnova.core.llm.LLMConfiguration} — Spring wiring
 * (read-only reference for understanding the setup)</li>
 * </ul>
 *
 * <h3>Internal (do not use outside this package)</h3>
 * <ul>
 * <li>{@code com.vnova.core.llm.internal.DefaultLLMService}</li>
 * <li>{@code com.vnova.core.llm.internal.LLMAdapterFactory}</li>
 * <li>{@link com.vnova.contracts.llm.LLMAdapter} — only for
 * implementing new provider adapters</li>
 * </ul>
 *
 * <p>
 * Architectural enforcement is automated by
 * {@code LLMArchitectureTest} in the test sources.
 * </p>
 */
package com.vnova.core.llm;
