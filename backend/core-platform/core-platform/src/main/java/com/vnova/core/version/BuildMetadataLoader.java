package com.vnova.core.version;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

/**
 * Loads build metadata from a generated classpath resource.
 */
@Component
public class BuildMetadataLoader {

    static final String DEFAULT_RESOURCE_LOCATION = "classpath:build-info.json";

    private static final Logger log = LoggerFactory.getLogger(BuildMetadataLoader.class);

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;

    public BuildMetadataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
    }

    public BuildMetadata load() {
        return load(DEFAULT_RESOURCE_LOCATION);
    }

    BuildMetadata load(String location) {
        Resource resource = resourceLoader.getResource(location);
        if (!resource.exists()) {
            log.warn("[VERSION] Build metadata file not found at {}", location);
            return BuildMetadata.empty();
        }

        try (InputStream inputStream = resource.getInputStream()) {
            JsonNode json = objectMapper.readTree(inputStream);
            return new BuildMetadata(
                    text(json, "serviceName"),
                    text(json, "version"),
                    text(json, "buildVersion"),
                    text(json, "buildTime"),
                    text(json, "commitHash"),
                    text(json, "environment"));
        } catch (IOException ex) {
            log.warn("[VERSION] Failed to parse build metadata from {}. Falling back to defaults.", location, ex);
            return BuildMetadata.empty();
        }
    }

    private static String text(JsonNode json, String key) {
        JsonNode node = json.get(key);
        return node != null && !node.isNull() ? node.asText() : null;
    }

    public record BuildMetadata(
            String serviceName,
            String version,
            String buildVersion,
            String buildTime,
            String commitHash,
            String environment) {

        static BuildMetadata empty() {
            return new BuildMetadata(null, null, null, null, null, null);
        }
    }
}
