<#
.SYNOPSIS
    Verifies the readiness of the Core AI Platform.
.DESCRIPTION
    Checks Java version, Maven presence, Port 8080 availability, and the readiness endpoint.
#>

$ErrorActionPreference = "Stop"

function Write-Info($msg) { Write-Host "[INFO] $msg" -ForegroundColor Cyan }
function Write-Success($msg) { Write-Host "[PASS] $msg" -ForegroundColor Green }
function Write-Error($msg) { Write-Host "[FAIL] $msg" -ForegroundColor Red; exit 1 }

Write-Info "Starting Platform Verification..."

# 1. Verify Java Version
Write-Info "Checking Java version..."
$javaVersion = java -version 2>&1 | Out-String
if ($javaVersion -match 'version "25') {
    Write-Success "Java 25 detected."
} elseif ($javaVersion -match 'version "21') {
    Write-Host "[WARN] Java 21 detected. Project standard is 21+, but 25 is recommended for this audit." -ForegroundColor Yellow
    Write-Success "Java 21 detected."
} else {
    Write-Error "Java 25 or 21 not found. Output: $javaVersion"
}

# 2. Verify Maven
Write-Info "Checking Maven installation..."
try {
    $mvnVersion = mvn -v | Out-String
    Write-Success "Maven detected: ($($mvnVersion.Split("`n")[0].Trim()))"
} catch {
    Write-Error "Maven (mvn) not found in PATH."
}

# 3. Check Port 8080
Write-Info "Checking if application is running on port 8080..."
$portCheck = Get-NetTCPConnection -LocalPort 8080 -ErrorAction SilentlyContinue
if ($portCheck) {
    Write-Success "Service listener detected on port 8080."
} else {
    Write-Error "No service listening on port 8080. Is the application started?"
}

# 4. Call Readiness Endpoint
Write-Info "Probing readiness endpoint..."
try {
    $response = Invoke-RestMethod -Uri "http://localhost:8080/internal/readiness" -Method Get
    if ($response.status -eq "READY") {
        Write-Success "Platform reports READY status (BootID: $($response.bootId))"
    } else {
        Write-Error "Platform status is: $($response.status). Reason: $($response.reason)"
    }
} catch {
    Write-Error "Failed to reach readiness endpoint: $($_.Exception.Message)"
}

Write-Host "`n[COMPLETED] Platform verification successful." -ForegroundColor Green
exit 0
