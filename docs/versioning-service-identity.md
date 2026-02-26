# Unified Versioning and Service Identity

## Build Metadata Generation

`core-platform` now generates `build-info.json` during Maven `process-resources` from:

- `core-platform/src/main/versioning/build-info.json`
- Maven project properties (`project.version`, `maven.build.timestamp`)
- Git metadata (`git.commit.id.abbrev`)

Generated output location:

- `core-platform/target/classes/build-info.json`

Fallback behavior:

- If `build-info.json` is missing or invalid at runtime, the app keeps starting.
- Missing fields resolve to safe fallback values (`unknown`) or service config defaults.

## Runtime Access

Central module: `com.vnova.core.version`

- `BuildMetadataLoader`: reads `build-info.json`
- `VersionInfo`: immutable runtime metadata model
- `VersionService`: single source of truth for version/build identity
- `VersionController`: API exposure
- `VersionLogger`: startup/shutdown structured logging
- `VersionMonitoringBinder`: metrics tags and identity gauge

## API Endpoints

- `GET /api/system/version`
  - Returns full `VersionInfo` JSON
  - Read-only and lightweight
- `GET /api/system/status`
  - Returns readiness + `serviceIdentity` block

Version metadata is also integrated into:

- `GET /api/v1/health`
- `GET /actuator/info` (`serviceIdentity` detail)

## Metadata Format

`build-info.json` format:

```json
{
  "serviceName": "core-platform",
  "version": "1.0.0-SNAPSHOT",
  "buildVersion": "1.0.0-SNAPSHOT",
  "buildTime": "2026-02-26T10:00:00Z",
  "commitHash": "abc1234",
  "environment": "unknown"
}
```

## Monitoring Usage

The `VersionMonitoringBinder` adds version labels to metrics and observations and registers:

- `vnova_service_identity_info`

Tag set:

- `service`
- `version`
- `build_version`
- `commit_hash`
- `environment`

Observation/tracing low-cardinality attributes added:

- `service`
- `version`
- `build_version`
- `commit_hash`
- `environment`

## Troubleshooting

If version fields show `unknown`:

1. Verify `build-info.json` exists in the built artifact (`target/classes` or packaged jar).
2. Verify `git-commit-id-maven-plugin` is running and repository metadata is available.
3. Check startup log warnings with `[VERSION]` prefix for missing/invalid fields.
4. Confirm `service.name`, `service.version`, and `vnova.platform.environment` are set correctly.
