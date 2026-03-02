package com.vnova.core.version;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.bootstrap.EnvironmentType;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import com.vnova.core.config.CorePlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.info.GitProperties;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VersionServiceTest {

    @Test
    void fallsBackSafelyWhenMetadataIsMissing() {
        VersionService service = createService(
                new BuildMetadataLoader.BuildMetadata(null, null, null, null, null, null),
                null,
                null,
                "core-platform",
                "1.2.3",
                EnvironmentType.LOCAL);

        VersionInfo info = service.getVersionInfo();
        assertEquals("core-platform", info.serviceName());
        assertEquals("1.2.3", info.version());
        assertEquals("1.2.3", info.buildVersion());
        assertEquals(VersionService.UNKNOWN, info.buildTime());
        assertEquals(VersionService.UNKNOWN, info.commitHash());
        assertEquals("LOCAL", info.environment());
    }

    @Test
    void usesBuildMetadataWhenAvailable() {
        BuildMetadataLoader.BuildMetadata metadata = new BuildMetadataLoader.BuildMetadata(
                "core-ai",
                "3.0.0",
                "3.0.0+100",
                "2026-02-26T08:00:00Z",
                "ffeedd1",
                "staging");

        BuildProperties buildProperties = buildProperties("3.0.0+101", "2026-02-26T09:00:00Z", "core-platform");
        GitProperties gitProperties = gitProperties("abc9999");
        VersionService service = createService(metadata, buildProperties, gitProperties, "fallback-name", "0.0.1",
                EnvironmentType.PROD);

        VersionInfo info = service.getVersionInfo();
        assertEquals("core-ai", info.serviceName());
        assertEquals("3.0.0", info.version());
        assertEquals("3.0.0+100", info.buildVersion());
        assertEquals("2026-02-26T08:00:00Z", info.buildTime());
        assertEquals("ffeedd1", info.commitHash());
        assertEquals("PROD", info.environment());
    }

    private VersionService createService(BuildMetadataLoader.BuildMetadata metadata,
            BuildProperties buildProperties,
            GitProperties gitProperties,
            String serviceName,
            String serviceVersion,
            EnvironmentType environment) {
        BuildMetadataLoader loader = new BuildMetadataLoader(new DefaultResourceLoader(), new ObjectMapper()) {
            @Override
            public BuildMetadata load() {
                return metadata;
            }
        };

        DefaultListableBeanFactory beanFactory = new DefaultListableBeanFactory();
        if (buildProperties != null) {
            beanFactory.registerSingleton("buildProperties", buildProperties);
        }
        if (gitProperties != null) {
            beanFactory.registerSingleton("gitProperties", gitProperties);
        }

        ObjectProvider<BuildProperties> buildProvider = beanFactory.getBeanProvider(BuildProperties.class);
        ObjectProvider<GitProperties> gitProvider = beanFactory.getBeanProvider(GitProperties.class);

        CorePlatformProperties corePlatformProperties = new CorePlatformProperties();
        corePlatformProperties.setName(serviceName);
        corePlatformProperties.setVersion(serviceVersion);

        PlatformProperties platformProperties = new PlatformProperties();
        platformProperties.setEnvironment(environment);
        platformProperties.setTenantMode(Boolean.TRUE);
        platformProperties.setMaxSessionTimeout(3600);

        return new VersionService(loader, buildProvider, gitProvider, corePlatformProperties, platformProperties);
    }

    private BuildProperties buildProperties(String version, String time, String artifact) {
        Properties values = new Properties();
        values.setProperty("version", version);
        values.setProperty("time", time);
        values.setProperty("artifact", artifact);
        return new BuildProperties(values);
    }

    private GitProperties gitProperties(String commitAbbrev) {
        Properties values = new Properties();
        values.setProperty("commit.id.abbrev", commitAbbrev);
        return new GitProperties(values);
    }
}
