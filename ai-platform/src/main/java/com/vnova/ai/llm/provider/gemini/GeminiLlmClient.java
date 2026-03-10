package com.vnova.ai.llm.provider.gemini;

import com.vnova.ai.config.LlmProperties;
import com.vnova.ai.llm.api.LlmClient;
import com.vnova.ai.llm.api.LlmRequest;
import com.vnova.ai.llm.api.LlmResponse;
import com.vnova.ai.llm.audit.LlmAuditService;
import com.vnova.ai.llm.security.sanitization.PromptBlockedException;
import com.vnova.ai.llm.security.sanitization.PromptSanitizationResult;
import com.vnova.ai.llm.security.sanitization.PromptSanitizer;
import com.vnova.ai.llm.usage.LlmUsageService;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class GeminiLlmClient implements LlmClient {

    private final GeminiApiClient geminiApiClient;
    private final GeminiUsageMapper usageMapper;
    private final LlmUsageService llmUsageService;
    private final LlmProperties llmProperties;
    private final PromptSanitizer promptSanitizer;
    private final LlmAuditService llmAuditService;

    public GeminiLlmClient(
            GeminiApiClient geminiApiClient,
            GeminiUsageMapper usageMapper,
            LlmUsageService llmUsageService,
            LlmProperties llmProperties,
            PromptSanitizer promptSanitizer,
            LlmAuditService llmAuditService
    ) {
        this.geminiApiClient = geminiApiClient;
        this.usageMapper = usageMapper;
        this.llmUsageService = llmUsageService;
        this.llmProperties = llmProperties;
        this.promptSanitizer = promptSanitizer;
        this.llmAuditService = llmAuditService;
    }

    @Override
    public LlmResponse generate(LlmRequest request) {
        String model = request.model() == null || request.model().isBlank()
                ? llmProperties.getModel()
                : request.model();
        String provider = provider();

        llmAuditService.captureRequestReceived(request, provider, model);

        PromptSanitizationResult sanitizationResult = promptSanitizer.sanitize(request, provider, model);
        llmAuditService.capturePromptSanitized(request, provider, model, sanitizationResult);

        if (sanitizationResult.blocked()) {
            llmAuditService.captureRequestBlocked(request, provider, model, sanitizationResult);
            throw new PromptBlockedException("Prompt blocked by security policy");
        }

        try {
            llmAuditService.captureProviderCallStarted(request, provider, model, sanitizationResult);

            GeminiDtos.GeminiGenerateResponse raw = geminiApiClient.generateContent(model, sanitizationResult.sanitizedPrompt());
            String text = extractText(raw);
            var usage = usageMapper.map(model, raw.usageMetadata);

            LlmResponse response = new LlmResponse(
                    provider,
                    model,
                    text,
                    null,
                    Map.of(),
                    usage,
                    raw.responseId
            );

            llmUsageService.capture(request, response);
            llmAuditService.captureProviderResponse(request, provider, model, sanitizationResult, request.requestId());
            return response;
        } catch (RuntimeException ex) {
            llmAuditService.captureProviderFailure(request, provider, model, sanitizationResult, ex);
            throw ex;
        }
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
