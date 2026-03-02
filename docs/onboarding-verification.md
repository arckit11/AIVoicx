# Developer Onboarding: Platform Verification Guide

Follow these steps to verify that your local environment and the Core AI Platform are correctly configured.

## Automated Verification

The platform provides automation scripts to run all checks below in a single command.

### Windows (PowerShell)
```powershell
./scripts/verify-bootstrap.ps1
```

### Linux / macOS / WSL (Bash)
```bash
chmod +x ./scripts/verify-bootstrap.sh
./scripts/verify-bootstrap.sh
```

## 1. Environment Verification

| Step | Command | Expected Output | Failure Reason | Action |
| :--- | :--- | :--- | :--- | :--- |
| **Java** | `java -version` | `openjdk version "25"` or higher | JDK not in PATH or wrong version | Install OpenJDK 25+ and update PATH |
| **Git** | `git status` | `On branch ...` | Not a git repository | Run `git init` or clone the project |
| **Port** | `netstat -ano | findstr :8080` | (Empty if port is free) | Port 8080 already in use | Stop other services or change `server.port` |

## 2. Build Verification

| Step | Command | Expected Output | Failure Reason | Action |
| :--- | :--- | :--- | :--- | :--- |
| **Build** | `mvn clean package -DskipTests` | `BUILD SUCCESS` | Maven dependency or plugin error | Check internet connection/VPN; check `pom.xml` |
| **Build Info** | `cat target/classes/META-INF/build-info.properties` | `build.version=1.0.0-SNAPSHOT` | Plugin `build-info` execution failed | Ensure `spring-boot-maven-plugin` is configured |
| **Git Info** | `cat target/classes/git.properties` | `git.commit.id.abbrev=...` | Git plugin failed or no `.git` folder | Ensure `.git` folder exists and plugin is active |

## 3. Runtime Verification (Bootstrap)

Start the application first: `mvn spring-boot:run`

| Step | Command | Expected Output | Failure Reason | Action |
| :--- | :--- | :--- | :--- | :--- |
| **Logs** | (View console output) | `[BOOTSTRAP] Starting application v1.0.0-SNAPSHOT... | BootID=boot-...` | Logger not initialized or prefix missing | Check `LifecycleEventLogger.java` or log levels |
| **DB Check** | (View console output) | `[BOOTSTRAP] Database validated successfully` | DB connection failed or H2 missing | Check `application-dev.yml` and H2 dependency |
| **Readiness** | `curl -s http://localhost:8080/internal/readiness` | `{"status":"READY","version":"1.0.0-SNAPSHOT",...}` | System logic incomplete or service down | Check `ReadinessService.java` or `CoreStartupOrchestrator` |
| **Info** | `curl -s http://localhost:8080/actuator/info` | `{"git":{"commit":{"id":"..."}},"build":{...}}` | Actuator info not enabled | Check `application.yml` management settings |

## 4. Shutdown Verification

| Step | Command | Expected Output | Failure Reason | Action |
| :--- | :--- | :--- | :--- | :--- |
| **Trigger** | `Ctrl+C` (in terminal) | `Shutdown sequence initiated` | Signal not captured correctly | Check `ShutdownEventListener.java` |
| **Sessions** | (In shutdown log) | `Active Sessions=0` | Session tracker failed | Check `SessionTracker.java` WebFilter |
| **Exit** | (Last line of log) | `Shutdown sequence completed` | Context closure hung | Check for non-daemon threads or long grace periods |

> [!TIP]
> Use `grep` (Linux/Mac) or `Select-String` (PowerShell) to filter logs if the output is too verbose.
