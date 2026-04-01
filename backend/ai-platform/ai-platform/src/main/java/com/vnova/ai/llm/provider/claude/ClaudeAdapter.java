// package com.vnova.ai.llm.provider.claude;

// import com.vnova.ai.llm.api.LlmClient;
// import com.vnova.ai.llm.api.LlmRequest;
// import com.vnova.ai.llm.api.LlmResponse;

// /**
//  * ClaudeAdapter integrates the platform with Anthropic Claude.
//  * It converts platform requests to Claude-compatible requests
//  * and maps Claude responses back to the platform response format.
//  */
// public class ClaudeAdapter implements LlmClient {

//     @Override
//     public LlmResponse generate(LlmRequest request) {

//         if (!validate(request)) {
//             throw new IllegalArgumentException("Invalid LLM request");
//         }

//         try {

//             // Convert platform request → Claude prompt
//             String prompt = request.getPrompt();

//             // Call Claude API (placeholder for now)
//             String result = callClaude(prompt);

//             // Map Claude response → platform response
//             LlmResponse response = new LlmResponse();
//             response.setOutput(result);

//             return response;

//         } catch (Exception e) {
//             throw new RuntimeException("Error communicating with Claude API", e);
//         }
//     }

//     @Override
//     public String provider() {
//         return "claude";
//     }

//     /**
//      * Placeholder method for calling Claude API.
//      */
//     private String callClaude(String prompt) {
//         return "Claude response for prompt: " + prompt;
//     }
// }