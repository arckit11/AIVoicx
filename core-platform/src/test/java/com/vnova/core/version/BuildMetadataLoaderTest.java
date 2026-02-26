package com.vnova.core.version;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BuildMetadataLoaderTest {

    private final BuildMetadataLoader loader = new BuildMetadataLoader(new DefaultResourceLoader(), new ObjectMapper());

    @Test
    void loadParsesBuildMetadataFromJson() {
        BuildMetadataLoader.BuildMetadata metadata = loader.load("classpath:version/test-build-info.json");

        assertEquals("core-platform-test", metadata.serviceName());
        assertEquals("2.1.0", metadata.version());
        assertEquals("2.1.0+42", metadata.buildVersion());
        assertEquals("2026-02-26T10:00:00Z", metadata.buildTime());
        assertEquals("abc1234", metadata.commitHash());
        assertEquals("staging", metadata.environment());
    }

    @Test
    void loadReturnsEmptyMetadataWhenResourceMissing() {
        BuildMetadataLoader.BuildMetadata metadata = loader.load("classpath:version/does-not-exist.json");

        assertNull(metadata.serviceName());
        assertNull(metadata.version());
        assertNull(metadata.buildVersion());
        assertNull(metadata.buildTime());
        assertNull(metadata.commitHash());
        assertNull(metadata.environment());
    }
}
