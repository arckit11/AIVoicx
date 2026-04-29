package com.vnova.ai.llm.security.sanitization;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class RegexSensitiveDataDetector implements SensitiveDataDetector {

    static final SanitizationRule EMAIL_RULE = new SanitizationRule(
            "email",
            Pattern.compile("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b"),
            SanitizationAction.MASK,
            "[MASKED:EMAIL]");

    static final SanitizationRule PHONE_RULE = new SanitizationRule(
            "phone",
            Pattern.compile("(?<!\\d)(?:\\+?\\d[\\d().\\s-]{7,}\\d)(?!\\d)"),
            SanitizationAction.MASK,
            "[MASKED:PHONE]");

    static final SanitizationRule BEARER_TOKEN_RULE = new SanitizationRule(
            "bearer_token",
            Pattern.compile("(?i)\\bBearer\\s+[A-Za-z0-9._\\-+/=]+"),
            SanitizationAction.BLOCK,
            "[REDACTED:TOKEN]");

    static final SanitizationRule API_KEY_RULE = new SanitizationRule(
            "api_key",
            Pattern.compile(
                    "(?i)(?:api[_-]?key|x-api-key)\\s*[:=]\\s*[A-Za-z0-9_\\-]{10,}|\\bAIza[0-9A-Za-z\\-_]{20,}\\b"),
            SanitizationAction.BLOCK,
            "[REDACTED:API_KEY]");

    static final SanitizationRule PASSWORD_RULE = new SanitizationRule(
            "password",
            Pattern.compile("(?i)\\b(password|passwd|secret)\\b\\s*[:=]\\s*[^\\s,;]+"),
            SanitizationAction.REDACT,
            "[REDACTED:PASSWORD]");

    static final SanitizationRule CARD_RULE = new SanitizationRule(
            "card_number",
            Pattern.compile("\\b(?:\\d[ -]*?){13,19}\\b"),
            SanitizationAction.BLOCK,
            "[REDACTED:CARD]");

    static final SanitizationRule CVV_RULE = new SanitizationRule(
            "cvv_code",
            Pattern.compile("(?i)\\b(?:cvv|cvc|security\\s*code)\\b\\s*(?:is\\s*)?[:=]?\\s*\\d{3,4}\\b"),
            SanitizationAction.BLOCK,
            "[REDACTED:CVV]");

    static final SanitizationRule OTP_RULE = new SanitizationRule(
            "otp_code",
            Pattern.compile("(?i)\\b(?:otp|one[ -]?time[ -]?password|verification\\s*code)\\b\\s*(?:is\\s*)?[:=]?\\s*\\d{4,8}\\b"),
            SanitizationAction.BLOCK,
            "[REDACTED:OTP]");

    static final SanitizationRule PIN_RULE = new SanitizationRule(
            "banking_pin",
            Pattern.compile("(?i)\\b(?:pin|atm\\s*pin|banking\\s*pin)\\b\\s*(?:is\\s*)?[:=]?\\s*\\d{4,6}\\b"),
            SanitizationAction.BLOCK,
            "[REDACTED:PIN]");

    static final SanitizationRule BANK_ACCOUNT_RULE = new SanitizationRule(
            "bank_account_number",
            Pattern.compile("(?i)\\b(?:account\\s*number|bank\\s*account(?:\\s*number)?)\\b\\s*(?:is\\s*)?[:=]?\\s*[A-Z0-9\\-]{6,20}\\b"),
            SanitizationAction.BLOCK,
            "[REDACTED:BANK_ACCOUNT]");

    static final SanitizationRule SENSITIVE_FIELD_RULE = new SanitizationRule(
            "sensitive_field_name",
            null,
            SanitizationAction.REDACT,
            "[REDACTED:FIELD]");

    private static final List<SanitizationRule> TEXT_RULES = List.of(
            EMAIL_RULE,
            PHONE_RULE,
            BEARER_TOKEN_RULE,
            API_KEY_RULE,
            PASSWORD_RULE,
            CARD_RULE,
            CVV_RULE,
            OTP_RULE,
            PIN_RULE,
            BANK_ACCOUNT_RULE
    );

    @Override
    public List<SensitiveDataFinding> detect(String prompt, Map<String, Object> metadata,
            PromptSanitizationPolicy policy) {
        List<SensitiveDataFinding> findings = new ArrayList<>();
        detectInText(prompt == null ? "" : prompt, "prompt", findings);
        detectInMetadata(metadata, "metadata", policy.sensitiveFieldNames(), findings);
        return findings;
    }

    private void detectInText(String text, String location, List<SensitiveDataFinding> findings) {
        if (text == null || text.isBlank()) {
            return;
        }

        for (SanitizationRule rule : TEXT_RULES) {
            if (rule.pattern().matcher(text).find()) {
                findings.add(new SensitiveDataFinding(rule, location));
            }
        }
    }

    private void detectInMetadata(
            Object value,
            String location,
            Set<String> sensitiveFieldNames,
            List<SensitiveDataFinding> findings) {
        if (value == null) {
            return;
        }

        if (value instanceof Map<?, ?> rawMap) {
            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                String key = entry.getKey() == null ? "unknown" : String.valueOf(entry.getKey());
                String childLocation = location + "." + key;

                if (isSensitiveKey(key, sensitiveFieldNames)) {
                    findings.add(new SensitiveDataFinding(SENSITIVE_FIELD_RULE, childLocation));
                }

                detectInMetadata(entry.getValue(), childLocation, sensitiveFieldNames, findings);
            }
            return;
        }

        if (value instanceof List<?> list) {
            for (int i = 0; i < list.size(); i++) {
                detectInMetadata(list.get(i), location + "[" + i + "]", sensitiveFieldNames, findings);
            }
            return;
        }

        if (value instanceof String stringValue) {
            detectInText(stringValue, location, findings);
            return;
        }

        // Avoid false positives from numeric counters/flags in metadata.
        // Sensitive numeric identifiers should be handled through key-based rules.
    }

    private boolean isSensitiveKey(String key, Set<String> sensitiveFieldNames) {
        if (key == null || key.isBlank()) {
            return false;
        }
        String normalized = key.toLowerCase(Locale.ROOT).replace('-', '_');
        for (String sensitiveName : sensitiveFieldNames) {
            if (normalized.contains(sensitiveName)) {
                return true;
            }
        }
        return false;
    }
}
