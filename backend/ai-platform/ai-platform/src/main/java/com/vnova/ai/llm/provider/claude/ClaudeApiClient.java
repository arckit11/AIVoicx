// package com.vnova.ai.llm.provider.claude;

// import com.vnova.ai.config.LlmProperties;
// import org.springframework.beans.factory.annotation.Value;
// import org.springframework.stereotype.Component;
// import org.springframework.web.client.RestClient;

// import java.util.Map;

// @Component
// public class ClaudeApiClient {

//     private final RestClient restClient;
//     private final LlmProperties llmProperties;
//     private final String apiKey;

//     public ClaudeApiClient(
//             RestClient.Builder builder,
//             LlmProperties llmProperties,
//             @Value("${vnova.llm.claude.base-url:https://api.claude.ai}") String baseUrl
//     ) {
//         this.restClient = builder.baseUrl(baseUrl).build();
//         this.llmProperties = llmProperties;
//         this.apiKey = llmProperties.getClaudeApiKey();
//     }

//     public ClaudeDtos.ClaudeGenerateResponse generateContent(String model, String prompt) {
//         Map<String, Object> payload = Map.of(
//                 "input", prompt,
//                 "model", model,
//                 "temperature", llmProperties.getClaudeTemperature(),
//                 "max_tokens", llmProperties.getClaudeMaxTokens()
//         );

//         return restClient.post()
//                 .uri("/v1/complete?key={apiKey}", apiKey)
//                 .body(payload)
//                 .retrieve()
//                 .body(ClaudeDtos.ClaudeGenerateResponse.class);
//     }
// }