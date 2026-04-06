package com.vnova.ai.llm.provider.gemini;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

public final class GeminiDtos {

    private GeminiDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GeminiGenerateResponse {
        public List<Candidate> candidates;
        public UsageMetadata usageMetadata;
        public String modelVersion;
        public String responseId;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Candidate {
        public Content content;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Content {
        public List<Part> parts;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Part {
        public String text;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UsageMetadata {
        public Integer promptTokenCount;
        public Integer candidatesTokenCount;
        public Integer totalTokenCount;
        public Integer thoughtsTokenCount;
        public Integer toolUsePromptTokenCount;
        public Integer cachedContentTokenCount;
    }
}

