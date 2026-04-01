package com.vnova.core.version;

import java.time.Instant;

/**
 * Immutable identity payload representing the running service instance.
 */
public record ServiceIdentity(
        String serviceName,
        String version,
        String buildVersion,
        String commitHash,
        String environment,
        String instanceId,
        Instant startupTimestamp) {
}
