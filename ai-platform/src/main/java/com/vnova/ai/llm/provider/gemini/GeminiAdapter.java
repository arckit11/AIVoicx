package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.llm.api.LlmClient;
import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.usage.TokenUsage;
import com.vnova.ai.logging.ModelRoutingLogger;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;

public class GeminiAdapter implements LlmClient {

    private final String apiKey; // store API key
    private final ModelRoutingLogger routingLogger = new ModelRoutingLogger();

    // Constructor accepting API key
    public GeminiAdapter(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public String provider() {
        return "Gemini";
    }

    @Override
    public LlmResponse generate(LlmRequest request) {

        // Log incoming request
        routingLogger.logRequest(request);

        // Create dummy response
        LlmResponse response = new LlmResponse(
                "Gemini",
                request.model(),
                "This is a dummy response for prompt: " + request.prompt(),
                "NONE",
                Collections.emptyMap(),
                new TokenUsage(
                        "dummy-prompt-id",
                        "dummy-response-id",
                        0, 0, 0, 0, 0, 0,
                        BigDecimal.ZERO,
                        Instant.now()
                ),
                "dummy-response-id"
        );

        // Log the response
        routingLogger.logResponse(request, response);

        return response;
    }
}

// //FOR USING GEMINI API

// package com.vnova.ai.llm.provider.gemini;

// import com.vnova.ai.llm.api.LlmClient;
// import com.vnova.ai.llm.api.LlmRequest;
// import com.vnova.ai.llm.api.LlmResponse;
// import com.vnova.ai.llm.usage.TokenUsage;
// import com.fasterxml.jackson.databind.JsonNode;
// import com.fasterxml.jackson.databind.ObjectMapper;
// import okhttp3.*;

// import java.io.IOException;
// import java.math.BigDecimal;
// import java.time.Instant;
// import java.util.Collections;

// public class GeminiAdapter implements LlmClient {

//     private static final String GEMINI_API_URL = "https://api.gemini.com/v1/llm/generate"; // replace with real Gemini endpoint
//     private final String apiKey;
//     private final OkHttpClient client;
//     private final ObjectMapper mapper;

//     public GeminiAdapter(String apiKey) {
//         this.apiKey = apiKey;
//         this.client = new OkHttpClient();
//         this.mapper = new ObjectMapper();
//     }

//     @Override
//     public String provider() {
//         return "Gemini";
//     }

//     @Override
//     public LlmResponse generate(LlmRequest request) {
//         try {
//             // Build JSON body
//             String jsonBody = mapper.writeValueAsString(Collections.singletonMap("prompt", request.prompt()));

//             RequestBody body = RequestBody.create(jsonBody, MediaType.get("application/json"));

//             // Build HTTP request
//             Request httpRequest = new Request.Builder()
//                     .url(GEMINI_API_URL)
//                     .post(body)
//                     .addHeader("Authorization", "Bearer " + apiKey)
//                     .build();

//             // Execute request
//             Response httpResponse = client.newCall(httpRequest).execute();

//             if (!httpResponse.isSuccessful()) {
//                 throw new IOException("Unexpected HTTP response: " + httpResponse);
//             }

//             // Parse JSON
//             JsonNode root = mapper.readTree(httpResponse.body().string());
//             String generatedText = root.path("response").asText(""); // adjust key based on Gemini's response

//             // Return LlmResponse
//             return new LlmResponse(
//                     "Gemini",
//                     request.model(),
//                     generatedText,
//                     "NONE",
//                     Collections.emptyMap(),
//                     new TokenUsage(
//                             request.requestId(),
//                             "gemini-response-id",
//                             0, 0, 0, 0, 0, 0,
//                             BigDecimal.ZERO,
//                             Instant.now()
//                     ),
//                     "gemini-response-id"
//             );

//         } catch (Exception e) {
//             throw new RuntimeException("Failed to generate response from Gemini", e);
//         }
//     }
// }