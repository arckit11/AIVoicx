# vNova Core Platform — Environment Configuration Contract

> **Module:** `core-platform`
> **Last Updated:** 2026-02-20
> **Audience:** Operators, DevOps Engineers, Platform Developers

---

## 1. Overview

The vNova Core Platform uses **Spring Boot profiles** to manage environment-specific configuration. A profile **must** be explicitly activated before the application will start. There is no implicit default — the platform enforces fail-fast behavior if no profile is set.

This document defines:

- The available profiles and their intended use
- How to activate a profile
- Required environment variables
- Expected startup behavior and failure modes

---

## 2. Available Profiles

| Profile     | Purpose                                                                 |
|-------------|-------------------------------------------------------------------------|
| `local`     | Local developer workstation. Verbose logging, SQL output, schema auto-update. |
| `dev`       | Shared development environment. Debug-level logging, schema auto-update.     |
| `staging`   | Pre-production validation. INFO-level logging, schema validation only.       |
| `prod`      | Production. WARN-level logging, no schema changes, minimal output.           |

### Rules

- **Exactly one** profile must be active at startup.
- Profiles must **never** be hardcoded in YAML files or application source code.
- Profile selection is solely controlled by external activation mechanisms (see §3).

---

## 3. Profile Activation

The active profile is set through **one** of the following mechanisms. Choose the method appropriate for your deployment target.

### 3.1 JVM Argument

Pass the profile as a system property when launching the JAR:

```bash
java -Dspring.profiles.active=dev -jar core-platform.jar
```

### 3.2 Environment Variable

Export the `SPRING_PROFILES_ACTIVE` variable before starting the application:

```bash
export SPRING_PROFILES_ACTIVE=staging
java -jar core-platform.jar
```

### 3.3 Docker

Set the variable in your Dockerfile or Compose file:

**Dockerfile:**
```dockerfile
ENV SPRING_PROFILES_ACTIVE=prod
```

**Docker Compose:**
```yaml
services:
  core-platform:
    image: vnova/core-platform:latest
    environment:
      - SPRING_PROFILES_ACTIVE=prod
```

### 3.4 Kubernetes

Inject the variable via a ConfigMap or directly in the Pod spec:

```yaml
env:
  - name: SPRING_PROFILES_ACTIVE
    value: "prod"
```

> **Important:** Do not set `spring.profiles.active` inside any `application*.yml` file. The platform relies on external activation to guarantee environment isolation.

---

## 4. Required Environment Variables

### 4.1 Mandatory

| Variable                   | Description                          | Example         |
|----------------------------|--------------------------------------|-----------------|
| `SPRING_PROFILES_ACTIVE`  | Selects the active configuration profile. Must be one of: `local`, `dev`, `staging`, `prod`. | `prod` |

### 4.2 Future Variables (Placeholder)

The following categories of variables will be required as the platform matures. Exact names and formats will be documented here as they are introduced.

| Category               | Description                                              |
|------------------------|----------------------------------------------------------|
| Database connection    | JDBC URL, username, password for PostgreSQL.             |
| LLM API credentials   | API keys for language model providers.                   |
| Observability          | Tracing endpoints, metrics exporters.                    |
| Security               | JWT signing keys, OAuth client credentials.              |

> **Security Policy:** Secrets (database passwords, API keys, signing keys) must **never** be committed to YAML files, source code, or version control. Use environment variables, Kubernetes Secrets, or a dedicated secrets manager (e.g., HashiCorp Vault, AWS Secrets Manager).

---

## 5. Startup Behavior

### 5.1 Successful Startup

When a valid profile is set, the application logs a confirmation banner:

```
==========================================================
 vNova Core Platform — Started Successfully
==========================================================
 Active Profiles   : dev
 Resolved Env      : dev
==========================================================
```

### 5.2 Failed Startup — No Profile Set

If no profile is explicitly activated, the application **refuses to start** and logs:

```
===========================================================
 FATAL: No active Spring profile detected.
===========================================================
 The vNova Core Platform requires an explicit profile to
 start. Set one of: local, dev, staging, prod

 How to fix:
   JVM arg  : -Dspring.profiles.active=dev
   Env var  : SPRING_PROFILES_ACTIVE=prod
   Docker   : ENV SPRING_PROFILES_ACTIVE=staging
===========================================================
```

The process then terminates with:

```
java.lang.IllegalStateException: No active Spring profile set.
  Use -Dspring.profiles.active=<profile> or set SPRING_PROFILES_ACTIVE
  environment variable. Allowed profiles: local, dev, staging, prod.
```

**Exit code:** Non-zero (application fails to start).

---

## 6. Configuration Binding

The active profile determines the value of the `vnova.platform.environment` property, which is bound to a validated Java type at startup.

| Profile   | Resolved `vnova.platform.environment` |
|-----------|---------------------------------------|
| `local`   | `local`                               |
| `dev`     | `dev`                                 |
| `staging` | `staging`                             |
| `prod`    | `prod`                                |

This property is validated at startup. If it is blank or missing, the application will fail with a validation error.

---

## 7. Quick Reference — Startup Commands

### Local Development

```bash
# Using JVM argument
java -Dspring.profiles.active=local -jar core-platform.jar

# Using environment variable
export SPRING_PROFILES_ACTIVE=local
java -jar core-platform.jar

# Using Maven (for development)
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### Production Deployment

```bash
SPRING_PROFILES_ACTIVE=prod java -jar core-platform.jar
```

### Docker

```bash
docker run -e SPRING_PROFILES_ACTIVE=prod vnova/core-platform:latest
```

---

## 8. Troubleshooting

| Symptom | Cause | Resolution |
|---------|-------|------------|
| `IllegalStateException: No active Spring profile set` | No profile was activated before startup. | Set `SPRING_PROFILES_ACTIVE` or pass `-Dspring.profiles.active`. |
| `vnova.platform.environment must not be blank` | The profile-specific YAML is missing or does not set the environment property. | Verify that the corresponding `application-<profile>.yml` exists and sets `vnova.platform.environment`. |
| Application starts but uses unexpected settings | Wrong profile is active. | Check the startup banner for `Active Profiles` and confirm it matches your intention. |

---

## 9. Change Log

| Date       | Author | Change                                      |
|------------|--------|---------------------------------------------|
| 2026-02-20 | —      | Initial version. Profiles, guard, binding.  |
