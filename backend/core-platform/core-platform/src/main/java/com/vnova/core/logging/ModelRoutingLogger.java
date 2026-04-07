package com.vnova.core.logging;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ModelRoutingLogger {

    private final ModelRoutingLogRepository logRepository;

    public ModelRoutingLogger(ModelRoutingLogRepository logRepository) {
        this.logRepository = logRepository;
    }

    @Transactional
    public void logEvent(String tenantId, String sessionId, String model, String inputText, String outputText) {
        logEvent(tenantId, sessionId, model, outputText, inputText, null);
    }

    @Transactional
    public void logEvent(
            String tenantId,
            String requestId,
            String modelName,
            String routingReason,
            String inputType,
            String userId) {
        ModelRoutingLog log = new ModelRoutingLog();
        log.setTenantId(tenantId);
        log.setRequestId(requestId);
        log.setModelName(modelName);
        log.setRoutingReason(routingReason);
        log.setInputType(inputType);
        log.setUserId(userId);

        logRepository.save(log);
    }
}
