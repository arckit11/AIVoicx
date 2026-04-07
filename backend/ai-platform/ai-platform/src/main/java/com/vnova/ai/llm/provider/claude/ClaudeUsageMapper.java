// package com.vnova.ai.llm.provider.claude;

// import com.vnova.ai.llm.usage.LlmUsage;
// import org.springframework.stereotype.Component;

// @Component
// public class ClaudeUsageMapper {

//     public LlmUsage map(String model, ClaudeDtos.Usage usage) {
//         if (usage == null) return null;
//         return new LlmUsage(
//                 model,
//                 usage.promptTokens != null ? usage.promptTokens : 0,
//                 usage.completionTokens != null ? usage.completionTokens : 0,
//                 usage.totalTokens != null ? usage.totalTokens : 0
//         );
//     }
// }