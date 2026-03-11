# Platform Bootstrap Readiness Checklist

Use this checklist to verify the operational health of a Core AI Platform instance during deployment or maintenance.

## 1. Environment Validation
- [ ] **JDK Version**: Verify Java 21+ is installed (`java -version`).
- [ ] **Git Status**: Ensure the working directory is clean or on the expected branch.
- [ ] **Port Availability**: Check that port `8080` (or configured `server.port`) is not in use.

## 2. Configuration Validation
- [ ] **Profile Active**: Verify `SPRING_PROFILES_ACTIVE` is set (e.g., `dev`, `prod`).
- [ ] **Secrets Present**: Ensure `platform.jwtSecret` and other mandatory fields are populated.
- [ ] **No Overrides**: Confirm bean overriding and circular references are disabled (default platform policy).

## 3. Build & Metadata Validation
- [ ] **Build Info**: Verify `target/classes/META-INF/build-info.properties` exists.
- [ ] **Git Info**: Verify `target/classes/git.properties` exists.
- [ ] **Artifact Version**: Confirm implementation version matches Maven `${project.version}`.

## 4. Database Connectivity Verification
- [ ] **Connection Establisment**: Check logs for successful HikariCP pool initialization.
- [ ] **Availability Check**: Verify `DatabaseValidationRunner` passed with `[BOOTSTRAP] Database validated successfully`.
- [ ] **Latency**: Ensure `SELECT 1` execution time is within acceptable limits.

## 5. Startup Log Verification
- [ ] **Structured Prefix**: Confirm all lifecycle logs start with `[BOOTSTRAP]`.
- [ ] **BootID Presence**: Verify a unique `boot-YYYYMMDD-HHMMSS-UUID` is present in every log line.
- [ ] **Version Stamp**: Confirm the application version is printed in the `Starting application...` log.
- [ ] **No Errors**: Ensure no `ERROR` or `FATAL` logs appear during the bootstrap sequence.

## 6. Readiness Endpoint Validation
- [ ] **Internal Readiness**: Call `GET /internal/readiness` and verify:
    - Status is `READY`.
    - `bootId` matches the startup logs.
    - `version` is correctly injected.
- [ ] **Actuator Info**: Call `GET /actuator/info` and verify full git/build metadata exposure.
- [ ] **Actuator Health**: Call `GET /actuator/health` and verify overall status is `UP`.

## 7. Shutdown Verification
- [ ] **Graceful Termination**: Send `SIGTERM` and verify:
    - New traffic is rejected.
    - Existing requests are given up to 20s to complete.
- [ ] **Shutdown Logs**: Confirm `Shutdown sequence initiated` audit log is emitted.
- [ ] **Session Audit**: Verify final active session count is logged correctly.
- [ ] **Clean Exit**: Confirm `Shutdown sequence completed` is the final log entry.
