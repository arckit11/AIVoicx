package com.vnova.core.version;

import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Adds runtime service identity details to /actuator/info.
 */
@Component
public class VersionInfoContributor implements InfoContributor {

    private final VersionService versionService;

    public VersionInfoContributor(VersionService versionService) {
        this.versionService = versionService;
    }

    @Override
    public void contribute(Info.Builder builder) {
        VersionInfo info = versionService.getVersionInfo();
        builder.withDetail("serviceIdentity", Map.of(
                "serviceName", info.serviceName(),
                "version", info.version(),
                "buildVersion", info.buildVersion(),
                "buildTime", info.buildTime(),
                "commitHash", info.commitHash(),
                "environment", info.environment(),
                "startupTimestamp", String.valueOf(info.startupTimestamp())));
    }
}
