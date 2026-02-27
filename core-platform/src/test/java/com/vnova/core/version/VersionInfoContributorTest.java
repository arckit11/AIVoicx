package com.vnova.core.version;

import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.info.Info;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VersionInfoContributorTest {

    @Test
    void contributesServiceIdentityToInfoEndpoint() {
        VersionService versionService = mock(VersionService.class);
        when(versionService.getVersionInfo()).thenReturn(new VersionInfo(
                "core-platform",
                "1.0.0",
                "1.0.0+1",
                "2026-02-26T08:00:00Z",
                "abc1234",
                "DEV",
                Instant.parse("2026-02-26T09:00:00Z")));

        VersionInfoContributor contributor = new VersionInfoContributor(versionService);
        Info.Builder builder = new Info.Builder();
        contributor.contribute(builder);

        Object detail = builder.build().getDetails().get("serviceIdentity");
        assertNotNull(detail);
        @SuppressWarnings("unchecked")
        Map<String, Object> serviceIdentity = (Map<String, Object>) detail;
        assertEquals("core-platform", serviceIdentity.get("serviceName"));
        assertEquals("1.0.0", serviceIdentity.get("version"));
        assertEquals("abc1234", serviceIdentity.get("commitHash"));
    }
}
