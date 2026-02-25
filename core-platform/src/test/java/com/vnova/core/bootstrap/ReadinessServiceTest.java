package com.vnova.core.bootstrap;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class ReadinessServiceTest {

    private CoreConfigurationModule coreConfigurationModule;
    private IdentityModule identityModule;
    private MemoryModule memoryModule;
    private ReadinessService readinessService;

    @BeforeEach
    void setUp() {
        coreConfigurationModule = Mockito.mock(CoreConfigurationModule.class);
        identityModule = Mockito.mock(IdentityModule.class);
        memoryModule = Mockito.mock(MemoryModule.class);
        readinessService = new ReadinessService(coreConfigurationModule, identityModule, memoryModule);
    }

    @Test
    void shouldBeReadyWhenAllModulesAreInitialized() {
        // Arrange
        when(coreConfigurationModule.isInitialized()).thenReturn(true);
        when(identityModule.isInitialized()).thenReturn(true);
        when(memoryModule.isInitialized()).thenReturn(true);

        // Act & Assert
        assertTrue(readinessService.isReady(), "ReadinessService should report ready when all modules are initialized");
    }

    @Test
    void shouldNotBeReadyWhenOneModuleFails() {
        // Arrange: Core module fails
        when(coreConfigurationModule.isInitialized()).thenReturn(false);
        when(identityModule.isInitialized()).thenReturn(true);
        when(memoryModule.isInitialized()).thenReturn(true);

        // Act & Assert
        assertFalse(readinessService.isReady(),
                "ReadinessService should NOT report ready when CoreConfigurationModule fails");

        // Arrange: Identity module fails
        when(coreConfigurationModule.isInitialized()).thenReturn(true);
        when(identityModule.isInitialized()).thenReturn(false);

        // Act & Assert
        assertFalse(readinessService.isReady(), "ReadinessService should NOT report ready when IdentityModule fails");

        // Arrange: Memory module fails
        when(identityModule.isInitialized()).thenReturn(true);
        when(memoryModule.isInitialized()).thenReturn(false);

        // Act & Assert
        assertFalse(readinessService.isReady(), "ReadinessService should NOT report ready when MemoryModule fails");
    }
}
