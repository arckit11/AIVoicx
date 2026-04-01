package com.vnova.ai.llm.security.sanitization;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@ConfigurationProperties(prefix = "vnova.llm.security.sanitization")
public class PromptSanitizationProperties {

    private boolean enabled = true;
    private boolean strictMode = false;
    private SanitizationAction defaultAction = SanitizationAction.MASK;
    private Map<String, SanitizationAction> ruleActions = new HashMap<>();
    private Set<String> sensitiveFieldNames = new HashSet<>();

    public PromptSanitizationProperties() {
        sensitiveFieldNames.addAll(Set.of(
                "password", "secret", "token", "authorization", "api_key", "apikey",
                "access_key", "client_secret", "card_number", "cvv", "tenant_internal_id",
                "customer_internal_id", "private_key",
                "otp", "pin", "bank_account", "routing_number", "cvc", "security_code"
        ));
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isStrictMode() {
        return strictMode;
    }

    public void setStrictMode(boolean strictMode) {
        this.strictMode = strictMode;
    }

    public SanitizationAction getDefaultAction() {
        return defaultAction;
    }

    public void setDefaultAction(SanitizationAction defaultAction) {
        this.defaultAction = defaultAction;
    }

    public Map<String, SanitizationAction> getRuleActions() {
        return ruleActions;
    }

    public void setRuleActions(Map<String, SanitizationAction> ruleActions) {
        this.ruleActions = ruleActions;
    }

    public Set<String> getSensitiveFieldNames() {
        return sensitiveFieldNames;
    }

    public void setSensitiveFieldNames(Set<String> sensitiveFieldNames) {
        this.sensitiveFieldNames = sensitiveFieldNames;
    }
}
