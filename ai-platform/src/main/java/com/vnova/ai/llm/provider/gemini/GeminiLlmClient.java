package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.api.LlmClient;
import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.usage.LlmUsageService;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GeminiLlmClient implements LlmClient {

    private final GeminiApiClient geminiApiClient;
    private final GeminiUsageMapper usageMapper;
    private final LlmUsageService llmUsageService;
    private final LlmProperties llmProperties;

    public GeminiLlmClient(
            GeminiApiClient geminiApiClient,
            GeminiUsageMapper usageMapper,
            LlmUsageService llmUsageService,
            LlmProperties llmProperties
    ) {
        this.geminiApiClient = geminiApiClient;
        this.usageMapper = usageMapper;
        this.llmUsageService = llmUsageService;
        this.llmProperties = llmProperties;
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        String model = request.model() == null || request.model().isBlank()
                ? llmProperties.getModel()
                : request.model();

        GeminiDtos.GeminiGenerateResponse raw = geminiApiClient.generateContent(model, request.prompt());
        String text = extractText(raw);
        var usage = usageMapper.map(model, raw.usageMetadata);

        LlmResponse response = new LlmResponse(
                "gemini",
                model,
                text,
                null,
                Map.of(),
                usage,
                raw.responseId
        );

        llmUsageService.capture(request, response);
        return response;
    }

    @Override
    public String provider() {
        return "gemini";
    }

    private String extractText(GeminiDtos.GeminiGenerateResponse raw) {
        if (raw == null || raw.candidates == null || raw.candidates.isEmpty()) {
            return "";
        }
        GeminiDtos.Candidate candidate = raw.candidates.get(0);
        if (candidate.content == null || candidate.content.parts == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (GeminiDtos.Part part : candidate.content.parts) {
            if (part.text != null) {
                sb.append(part.text);
            }
        }
        return sb.toString();
    }
}

