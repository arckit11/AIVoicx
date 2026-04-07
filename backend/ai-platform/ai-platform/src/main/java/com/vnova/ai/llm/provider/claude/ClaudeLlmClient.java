// package com.vnova.ai.llm.provider.claude;

// import com.vnova.ai.config.LlmProperties;
// import com.vnova.ai.llm.api.LlmClient;
// import com.vnova.ai.llm.api.LlmRequest;
// import com.vnova.ai.llm.api.LlmResponse;
// import com.vnova.ai.llm.usage.LlmUsageService;
// import org.springframework.stereotype.Component;

// import java.util.Map;

// @Component
// public class ClaudeLlmClient implements LlmClient {

//     private final ClaudeApiClient apiClient;
//     private final ClaudeUsageMapper usageMapper;
//     private final LlmUsageService llmUsageService;
//     private final LlmProperties llmProperties;

//     public ClaudeLlmClient(
//             ClaudeApiClient apiClient,
//             ClaudeUsageMapper usageMapper,
//             LlmUsageService llmUsageService,
//             LlmProperties llmProperties
//     ) {
//         this.apiClient = apiClient;
//         this.usageMapper = usageMapper;
//         this.llmUsageService = llmUsageService;
//         this.llmProperties = llmProperties;
//     }

//     @Override
//     public LlmResponse generate(LlmRequest request) {
//         String model = request.model() == null || request.model().isBlank()
//                 ? llmProperties.getClaudeModel()
//                 : request.model();

//         ClaudeDtos.ClaudeGenerateResponse raw = apiClient.generateContent(model, request.prompt());
//         String text = extractText(raw);
//         var usage = usageMapper.map(model, raw.usage);

//         LlmResponse response = new LlmResponse(
//                 "claude",
//                 model,
//                 text,
//                 null,
//                 Map.of(),
//                 usage,
//                 raw.id
//         );

//         llmUsageService.capture(request, response);
//         return response;
//     }

//     @Override
//     public String provider() {
//         return "claude";
//     }

//     private String extractText(ClaudeDtos.ClaudeGenerateResponse raw) {
//         if (raw == null || raw.output == null || raw.output.isEmpty()) {
//             return "";
//         }
//         StringBuilder sb = new StringBuilder();
//         for (ClaudeDtos.OutputPart part : raw.output) {
//             if (part.text != null) {
//                 sb.append(part.text);
//             }
//         }
//         return sb.toString();
//     }
// }