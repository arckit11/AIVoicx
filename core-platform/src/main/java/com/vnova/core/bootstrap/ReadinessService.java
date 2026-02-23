package com.vnova.core.bootstrap;

import org.springframework.stereotype.Component;

/**
 * Centralizes readiness evaluation by checking all module initialization
 * states.
 */
@Component
public class ReadinessService {

    private final CoreConfigurationModule coreConfigurationModule;
    private final IdentityModule identityModule;
    private final MemoryModule memoryModule;

    public ReadinessService(CoreConfigurationModule coreConfigurationModule,
            IdentityModule identityModule,
            MemoryModule memoryModule) {
        this.coreConfigurationModule = coreConfigurationModule;
        this.identityModule = identityModule;
        this.memoryModule = memoryModule;
    }

    public boolean isReady() {
        return coreConfigurationModule.isInitialized()
                && identityModule.isInitialized()
                && memoryModule.isInitialized();
    }
}
