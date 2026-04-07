package com.vnova.core.version;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.binder.MeterBinder;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;
import org.springframework.boot.actuate.autoconfigure.metrics.MeterRegistryCustomizer;
import org.springframework.stereotype.Component;

/**
 * Registers version metadata as metrics tags for operator filtering.
 */
@Component
public class VersionMonitoringBinder
        implements MeterBinder, MeterRegistryCustomizer<MeterRegistry>, ObservationFilter {

    private final VersionService versionService;

    public VersionMonitoringBinder(VersionService versionService) {
        this.versionService = versionService;
    }

    @Override
    public void customize(MeterRegistry registry) {
        registry.config().commonTags(versionTags());
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder("vnova_service_identity_info", () -> 1.0d)
                .description("Static identity marker tagged with service build metadata")
                .tags(versionTags())
                .register(registry);
    }

    @Override
    public Observation.Context map(Observation.Context context) {
        VersionInfo info = versionService.getVersionInfo();
        context.addLowCardinalityKeyValue(io.micrometer.common.KeyValue.of("service", info.serviceName()));
        context.addLowCardinalityKeyValue(io.micrometer.common.KeyValue.of("version", info.version()));
        context.addLowCardinalityKeyValue(io.micrometer.common.KeyValue.of("build_version", info.buildVersion()));
        context.addLowCardinalityKeyValue(io.micrometer.common.KeyValue.of("commit_hash", info.commitHash()));
        context.addLowCardinalityKeyValue(io.micrometer.common.KeyValue.of("environment", info.environment()));
        return context;
    }

    private Iterable<Tag> versionTags() {
        VersionInfo info = versionService.getVersionInfo();
        return Tags.of(
                "service", info.serviceName(),
                "version", info.version(),
                "build_version", info.buildVersion(),
                "commit_hash", info.commitHash(),
                "environment", info.environment());
    }
}
