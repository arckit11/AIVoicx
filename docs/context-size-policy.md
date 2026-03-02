# Context Size Policy

## Overview
This document defines the size policy for conversational memory to ensure that the accumulated prompt context does not exceed the model's token limits and maintains optimal performance throughout the lifecycle of customer interactions.

## Token-Based Threshold
We have implemented a **token-based threshold** over a simple message/turn-count threshold for several critical reasons:
1. **Accuracy**: LLMs process text in terms of tokens, not conversations or turns. A single user prompt could be 10 tokens or 1000 tokens. Using token-based thresholds guarantees we safely stay within the context window limits.
2. **Predictability & Economics**: It allows for precise capacity planning and cost estimation, since API pricing scaling is directly tied to token counts.
3. **Safety**: Token limitations prevent sudden "context limit exceeded" errors. Turn counts easily break if user inputs or assistant outputs are unexpectedly verbose.

## Parameters
1. `maxTokensPerSession` (Default: 4000): The absolute maximum number of tokens allowed in an active session context before the underlying LLM's context window limit is risked.
2. `safeMarginPercentage` (Default: 80%): The percentage capacity at which we proactively trigger context pruning or summarization. This ensures there is sufficient room for the upcoming request prompt and the anticipated LLM response generation.

## Token Estimation Calculation
Currently, token amounts are estimated using fast heuristic approximations prior to actual prompt submission:
- **Heuristic Approach**: As a general rule-of-thumb, 1 word approximates to ~1.3 tokens or 1 character approximates to ~0.25 tokens (for standard English text).
- **Extensible Design**: The system abstracts threshold calculations to support swapping out heuristic estimators with exact model-specific tokenizers (e.g., using libraries similar to `tiktoken` for OpenAI models) in the future.

## Architecture & Extensibility
The `ContextSizePolicy` class abstracts these threshold calculations from memory management consumers. It relies on the `ContextSizePolicyProperties` class which successfully binds to the `memory.context.policy` configuration block in `application.yml`. This design specifically allows environments (e.g. `dev`, `staging`, `prod`) to freely override these thresholds via environment variables or properties without introducing code changes.
