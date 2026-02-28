package com.vnova.core.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class EncryptionPropertiesTest {
    @Test
    void failsStartupIfKeyMissing() {
        ApplicationContextRunner contextRunner = new ApplicationContextRunner()
                .withUserConfiguration(TestConfig.class)
                .withPropertyValues(); // No key provided

        assertThatThrownBy(() -> contextRunner.run(ctx -> {}))
                .hasRootCauseInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Encryption key must be provided");
    }

    @Configuration
    @EnableConfigurationProperties(EncryptionProperties.class)
    static class TestConfig {}
}
