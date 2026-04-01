package com.vnova.core.version;

import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;

/**
 * Centralized source of truth for runtime version/build identity.
 */
@Service
public class VersionService {

    public static final String UNKNOWN = "unknown";

    private static final Logger log = LoggerFactory.getLogger(VersionService.class);

    private final VersionInfo versionInfo;

    public VersionService(BuildMetadataLoader buildMetadataLoader,
            ObjectProvider<BuildProperties> buildPropertiesProvider,
            ObjectProvider<GitProperties> gitPropertiesProvider,
            CorePlatformProperties serviceProperties,
            PlatformProperties platformProperties) {
        BuildMetadataLoader.BuildMetadata metadata = buildMetadataLoader.load();
        BuildProperties buildProperties = buildPropertiesProvider.getIfAvailable();
        GitProperties gitProperties = gitPropertiesProvider.getIfAvailable();
        this.versionInfo = buildVersionInfo(metadata, buildProperties, gitProperties, serviceProperties, platformProperties);
    }

    public VersionInfo getVersionInfo() {
        return versionInfo;
    }

    public ServiceIdentity getServiceIdentity(String instanceId) {
        return new ServiceIdentity(
                versionInfo.serviceName(),
                versionInfo.version(),
                versionInfo.buildVersion(),
                versionInfo.commitHash(),
                versionInfo.environment(),
                instanceId,
                versionInfo.startupTimestamp());
    }

    private VersionInfo buildVersionInfo(BuildMetadataLoader.BuildMetadata metadata,
            BuildProperties buildProperties,
            GitProperties gitProperties,
            CorePlatformProperties serviceProperties,
            PlatformProperties platformProperties) {
        String buildVersionFromProperties = buildProperties != null ? buildProperties.getVersion() : null;
        String buildTimeFromProperties = buildProperties != null && buildProperties.getTime() != null
                ? buildProperties.getTime().toString()
                : null;
        String serviceNameFromProperties = buildProperties != null ? buildProperties.getArtifact() : null;
        String commitFromGit = gitProperties != null ? gitProperties.get("commit.id.abbrev") : null;
        String fullCommitFromGit = gitProperties != null ? gitProperties.get("commit.id") : null;
        String runtimeEnvironment = platformProperties.getEnvironment() != null
                ? platformProperties.getEnvironment().name()
                : null;

        String version = resolve("version",
                metadata.version(),
                serviceProperties.getVersion(),
                buildVersionFromProperties);

        VersionInfo resolved = new VersionInfo(
                resolve("serviceName",
                        metadata.serviceName(),
                        serviceProperties.getName(),
                        serviceNameFromProperties),
                version,
                resolve("buildVersion",
                        metadata.buildVersion(),
                        buildVersionFromProperties,
                        version),
                resolve("buildTime",
                        metadata.buildTime(),
                        buildTimeFromProperties),
                resolve("commitHash",
                        metadata.commitHash(),
                        commitFromGit,
                        fullCommitFromGit),
                resolve("environment",
                        runtimeEnvironment,
                        metadata.environment()),
                Instant.now());

        log.info(
                "[VERSION] service={} | version={} | buildVersion={} | commitHash={} | environment={} | startupTimestamp={}",
                resolved.serviceName(),
                resolved.version(),
                resolved.buildVersion(),
                resolved.commitHash(),
                resolved.environment(),
                resolved.startupTimestamp());

        return resolved;
    }

    private String resolve(String fieldName, String... candidates) {
        String resolved = Arrays.stream(candidates)
                .filter(this::isValidValue)
                .map(String::trim)
                .findFirst()
                .orElse(null);

        if (resolved == null) {
            log.warn("[VERSION] Missing or invalid '{}' metadata. Falling back to '{}'.", fieldName, UNKNOWN);
            return UNKNOWN;
        }

        return resolved;
    }

    private boolean isValidValue(String value) {
        if (value == null) {
            return false;
        }

        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return false;
        }

        if (trimmed.contains("${") && trimmed.contains("}")) {
            return false;
        }

        return !"null".equalsIgnoreCase(trimmed);
    }
}
