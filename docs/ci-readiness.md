# CI/CD: Platform Readiness Validation

This guide provides a reference implementation for integrating the platform's bootstrap and readiness checks into a CI/CD pipeline, specifically for GitHub Actions.

## GitHub Actions Workflow Snippet

The following snippet demonstrates how to build, start, and verify the platform using the project's automation scripts.

```yaml
name: Platform Readiness Audit

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  readiness-check:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout Code
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: 'maven'

      - name: Build with Maven
        run: mvn clean package -DskipTests

      - name: Start Application
        run: |
          mvn spring-boot:run &
          echo "APP_PID=$!" >> $GITHUB_ENV
        env:
          SPRING_PROFILES_ACTIVE: dev

      - name: Verify Readiness
        run: |
          chmod +x ./scripts/verify-bootstrap.sh
          # Wait for application to be ready using the automation script
          # The script already handles the endpoint probe and exit codes
          ./scripts/verify-bootstrap.sh
        timeout-minutes: 2

      - name: Clean Shutdown
        if: always()
        run: |
          if [ -n "$APP_PID" ]; then
            echo "Sending SIGTERM to process $APP_PID..."
            kill -15 $APP_PID
            # Give it a few seconds for our graceful shutdown to log final metrics
            sleep 5
            # Verify process is gone
            if ps -p $APP_PID > /dev/null; then
              echo "Process still running, forcing shutdown..."
              kill -9 $APP_PID
            fi
          fi
```

## Key Pipeline Components

### 1. Background Execution
The application is started in the background using `&`. We capture its PID (`$!`) to ensure we can signal it later for a clean exit.

### 2. Automation Reuse
By calling `./scripts/verify-bootstrap.sh`, we ensure that the CI environment is validated against the **exact same criteria** as a developer's local machine. This prevents "it works on my machine" issues.

### 3. Graceful Shutdown Audit
The `Clean Shutdown` step uses `kill -15 (SIGTERM)`. This triggers the `ShutdownEventListener` implemented in the core platform, allowing it to log final session metrics to the CI console before the job completes.

### 4. Failure Handling
The `Verify Readiness` step has a `timeout-minutes: 2` constraint. If the application hangs or fails to reach `READY` status within 120 seconds, the pipeline fails immediately.
