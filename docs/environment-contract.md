# vNova Core Platform — Environment Configuration Contract

> **Module:** `core-platform`
> **Last Updated:** 2026-02-24
> **Audience:** Operators, DevOps Engineers, Platform Developers

---

## 1. Overview

The vNova Core Platform utilizes a strict, fail-fast configuration model. Configuration is managed through a combination of **Spring Boot Profiles** for baseline environment settings and **Environment Variable Overrides** for runtime injection and secrets management.

This document defines:
- The property precedence hierarchy
- How to override configuration at runtime
- Validation and fail-fast guarantees
- Best practices for secure deployments

---

## 2. Environment Variable Override

The platform leverages Spring Boot's **relaxed binding** to map system environment variables to internal configuration properties. Any property defined in YAML can be overridden by a corresponding environment variable.

### Format Convention
Environment variables must follow the **uppercase-underscore** format:
*   `vnova.platform.environment` → `VNOVA_PLATFORM_ENVIRONMENT`
*   `vnova.rest.base-url` → `VNOVA_REST_BASE_URL`
*   `service.name` → `SERVICE_NAME`

### Usage Examples

**Windows (PowerShell):**
```powershell
$env:VNOVA_PLATFORM_ENVIRONMENT = "prod"
mvn spring-boot:run
```

**macOS / Linux:**
```bash
export VNOVA_PLATFORM_ENVIRONMENT=prod
java -jar core-platform.jar
```

**JVM System Property Alternative:**
Configuration can also be provided via JVM arguments (`-D`), which takes the highest precedence:
```bash
java -Dvnova.platform.environment=prod -jar core-platform.jar
```

---

## 3. Property Precedence Order

In a production environment, configuration is resolved based on the following precedence hierarchy (highest at the top):

1.  **JVM System Properties** (`-Dproperty=value`)
2.  **Environment Variables** (`PROPERTY=value`)
3.  **Profile-Specific YAML** (`application-{profile}.yml`)
4.  **Base YAML Configuration** (`application.yml`)

**Critical Rules:**
- Higher levels **completely override** lower ones.
- Overrides do NOT disable validation; they provide the data to be validated.
- If a property is required (e.g., URLs), it must resolve at one of these levels or startup will fail.

---

## 4. Docker & Container Usage

Containerized deployments rely on environment variable overrides to inject environment-specific state and secrets without modifying the image.

### Dockerfile Example
```dockerfile
# Baseline environment settings
ENV SPRING_PROFILES_ACTIVE=prod
ENV VNOVA_PLATFORM_ENVIRONMENT=prod
```

### Docker Compose Example
```yaml
services:
  core-platform:
    image: vnova/core-platform:latest
    environment:
      - SPRING_PROFILES_ACTIVE=staging
      - VNOVA_PLATFORM_ENVIRONMENT=staging
      - AI_PLATFORM_URL=http://ai-platform:8081
```

---

## 5. Validation & Fail-Fast Enforcement

The platform implements a **"No Silent Failures"** policy. The override capability does not weaken the platform's safety guarantees:

*   **Type Safety:** Properies like `VNOVA_PLATFORM_ENVIRONMENT` are bound to Enums (`EnvironmentType`). Invalid values (e.g., `banana`) cause immediate binding failure.
*   **Missing Configuration:** Properties marked with `@NotNull` or `@NotBlank` must be provided. Missing values prevent the application from starting.
*   **No Fallback Defaults:** Critical variables (URLs, metadata) have **no fallback defaults** in the code to prevent accidental misconfiguration in production.
*   **Lifecycle Guard:** If configuration is invalid, the `ApplicationReadyEvent` will **NOT** fire, and the application will terminate with a non-zero exit code.

### Example Failure Message
```text
[BOOT][FATAL] Application failed to start
Reason: Failed to bind properties under 'vnova.platform.environment' 
to com.vnova.core.bootstrap.EnvironmentType | No enum constant ...
```

---

## 6. Secret Management Policy

vNova enforces a zero-trust policy for sensitive configuration. All platform secrets must be managed according to the following rules:

1.  **No Hardcoding:** Secrets (API keys, JWT secrets, DB passwords) must **NEVER** be committed to Java source code or YAML configuration files.
2.  **Strict Runtime Injection:** Secrets must be injected exclusively via environment variables or a secure secret store.
3.  **No Fallback Defaults:** Secret properties must not have default values in the code or `${VAR:default}` patterns in YAML.
4.  **Fail-Fast Enforcement:** Missing secrets will cause the application to fail during the configuration binding phase, preventing service exposure.
5.  **Log Masking:** All sensitive properties classes must override `toString()` to mask values (e.g., `******`), preventing accidental leakage in log streams.

### Example: Production Secret Injection (Docker)
```yaml
services:
  ai-platform:
    environment:
      - VNOVA_LLM_API_KEY=${LLM_API_KEY}
```

---

## 7. Change Log

| Date       | Author | Change                                           |
|------------|--------|--------------------------------------------------|
| 2026-02-20 | —      | Initial version. Profiles and binding basics.    |
| 2026-02-24 | —      | Formalized override contract, precedence, and safety. |
