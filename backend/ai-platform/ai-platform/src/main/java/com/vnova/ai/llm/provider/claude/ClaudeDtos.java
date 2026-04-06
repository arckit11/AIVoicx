// package com.vnova.ai.llm.provider.claude;

// import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
// import java.util.List;

// public final class ClaudeDtos {

//     private ClaudeDtos() {}

//     @JsonIgnoreProperties(ignoreUnknown = true)
//     public static class ClaudeGenerateResponse {
//         public String id;
//         public List<OutputPart> output;
//         public Usage usage;
//     }

//     @JsonIgnoreProperties(ignoreUnknown = true)
//     public static class OutputPart {
//         public String text;
//     }

//     @JsonIgnoreProperties(ignoreUnknown = true)
//     public static class Usage {
//         public Integer promptTokens;
//         public Integer completionTokens;
//         public Integer totalTokens;
//     }
// }