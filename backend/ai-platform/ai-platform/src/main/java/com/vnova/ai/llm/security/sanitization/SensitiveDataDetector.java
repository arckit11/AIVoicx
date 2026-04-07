package com.vnova.ai.llm.security.sanitization;

import java.util.List;
import java.util.Map;

public interface SensitiveDataDetector {
    List<SensitiveDataFinding> detect(String prompt, Map<String, Object> metadata, PromptSanitizationPolicy policy);
}
