package com.vnova.core.memory.entity;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import com.vnova.core.security.EncryptionProperties;

class EncryptionFailureScenariosIT {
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

    @Test
    void handlesCorruptedEncryptedValueSafely() {
        // Simulate corrupted encrypted value
        com.vnova.core.security.AesEncryptionUtil util = new com.vnova.core.security.AesEncryptionUtil(new byte[32]);
        assertThatThrownBy(() -> util.decrypt("not-a-valid-base64"))
                .isInstanceOf(com.vnova.core.security.AesEncryptionUtil.EncryptionException.class)
                .hasMessageContaining("Decryption failed");
    }
}
