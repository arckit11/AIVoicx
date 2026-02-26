package com.vnova.core.version;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VersionMonitoringBinderTest {

    @Test
    void registersIdentityGaugeAndCommonVersionTags() {
        VersionService versionService = mock(VersionService.class);
        when(versionService.getVersionInfo()).thenReturn(new VersionInfo(
                "core-platform",
                "2.0.0",
                "2.0.0+10",
                "2026-02-26T08:00:00Z",
                "abcd111",
                "PROD",
                Instant.parse("2026-02-26T09:00:00Z")));

        VersionMonitoringBinder binder = new VersionMonitoringBinder(versionService);
        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        binder.customize(registry);
        binder.bindTo(registry);

        Gauge identity = registry.find("vnova_service_identity_info").gauge();
        assertNotNull(identity);
        assertEquals("2.0.0", identity.getId().getTag("version"));
        assertEquals("PROD", identity.getId().getTag("environment"));

        Counter counter = Counter.builder("vnova_test_counter").register(registry);
        assertEquals("2.0.0", counter.getId().getTag("version"));
        assertEquals("core-platform", counter.getId().getTag("service"));

        Observation.Context context = binder.map(new Observation.Context());
        assertEquals("2.0.0", context.getLowCardinalityKeyValue("version").getValue());
        assertEquals("core-platform", context.getLowCardinalityKeyValue("service").getValue());
    }
}
