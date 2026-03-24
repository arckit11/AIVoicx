package com.vnova.logging;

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
        ModelRoutingLog log = new ModelRoutingLog();
        log.setTenantId(tenantId);
        log.setSessionId(sessionId);
        log.setModel(model);
        log.setInputText(inputText);
        log.setOutputText(outputText);

        logRepository.save(log);
    }
}