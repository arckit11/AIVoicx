#!/bin/bash

# SYNOPSIS: Verifies the readiness of the Core AI Platform.
# DESCRIPTION: Checks Java version, Maven presence, Port 8080 availability, and the readiness endpoint.

set -e

GREEN='\033[0;32m'
RED='\033[0;31m'
CYAN='\033[0;36m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

info() { echo -e "${CYAN}[INFO] $1${NC}"; }
success() { echo -e "${GREEN}[PASS] $1${NC}"; }
error() { echo -e "${RED}[FAIL] $1${NC}"; exit 1; }
warn() { echo -e "${YELLOW}[WARN] $1${NC}"; }

info "Starting Platform Verification..."

# 1. Verify Java Version
info "Checking Java version..."
JAVA_VER=$(java -version 2>&1 | head -n 1)
if [[ "$JAVA_VER" == *"version \"25"* ]]; then
    success "Java 25 detected."
elif [[ "$JAVA_VER" == *"version \"21"* ]]; then
    warn "Java 21 detected. Project standard is 21+, but 25 is recommended for this audit."
    success "Java 21 detected."
else
    error "Java 25 or 21 not found. Output: $JAVA_VER"
fi

# 2. Verify Maven
info "Checking Maven installation..."
if command -v mvn &> /dev/null; then
    MVN_VER=$(mvn -v | head -n 1)
    success "Maven detected: $MVN_VER"
else
    error "Maven (mvn) not found in PATH."
fi

# 3. Check Port 8080
info "Checking if application is running on port 8080..."
if lsof -Pi :8080 -sTCP:LISTEN -t >/dev/null ; then
    success "Service listener detected on port 8080."
elif netstat -an | grep 8080 | grep LISTEN >/dev/null ; then
    success "Service listener detected on port 8080."
else
    error "No service listening on port 8080. Is the application started?"
fi

# 4. Call Readiness Endpoint
info "Probing readiness endpoint..."
RESPONSE=$(curl -s http://localhost:8080/internal/readiness)
STATUS=$(echo $RESPONSE | grep -o '"status":"[^"]*' | cut -d'"' -f4)
BOOT_ID=$(echo $RESPONSE | grep -o '"bootId":"[^"]*' | cut -d'"' -f4)

if [ "$STATUS" == "READY" ]; then
    success "Platform reports READY status (BootID: $BOOT_ID)"
else
    REASON=$(echo $RESPONSE | grep -o '"reason":"[^"]*' | cut -d'"' -f4)
    error "Platform status is: $STATUS. Reason: $REASON"
fi

echo -e "\n${GREEN}[COMPLETED] Platform verification successful.${NC}"
exit 0
