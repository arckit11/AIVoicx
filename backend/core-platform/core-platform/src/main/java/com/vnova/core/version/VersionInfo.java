package com.vnova.core.version;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/**
 * Immutable runtime version and build identity snapshot.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record VersionInfo(
        String serviceName,
        String version,
        String buildVersion,
        String buildTime,
        String commitHash,
        String environment,
        Instant startupTimestamp) {
}
