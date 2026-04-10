# VNova Testing & Architecture Compliance Guide

## 1. Application Status

### Current Deployment
- **Frontend**: Running on http://localhost:5176 (Vite dev server)
- **Backend**: Running on http://localhost:8080 (Spring Boot 3.3.0)
- **Database**: PostgreSQL 16.11 at 103.86.177.181:5435/voixdb
  - Credentials: voixuser / voixpass123

### Recent Fixes Applied
1. ✅ **Enhanced Error Handling in Login.tsx**
   - Session creation errors now display to user instead of silent failure
   - Improved logging for debugging JWT token flow
   - Better error messages from API helper

2. ✅ **Improved API Error Reporting**
   - apiHelper.ts now includes backend response body in error messages
   - Both authGet and authPost include error details
   - Helps identify validation errors or permission issues

3. ✅ **Session Persistence Verified**
   - Zustand store correctly loads sessionId from localStorage on init
   - setSessionId() correctly saves to localStorage
   - Logout properly clears session state

---

## 2. Testing Flow

### Phase 1: Session Creation Test

1. **Open Browser to Frontend**
   ```
   http://localhost:5176
   ```

2. **Attempt Login with Test Credentials**
   - Email: test@voixmail.com
   - Password: Test123!@
   - Or register a new account

3. **Observe Error Messages**
   - If session creation fails, you should see error on login screen like:
     ```
     Session initialization failed: API error: 500 Internal Server Error - {...error details...}
     ```
   - Browser console (F12 > Console) should show:
     ```
     Initiating session creation with tenant_id: {UUID} user_id: {value}
     ```

4. **Check Browser Storage (F12 > Application > Local Storage)**
   - Verify `vnova_auth_token` is saved
   - Verify `vnova_active_session_id` appears after successful session creation
   - Verify `vnova_auth_user` contains user info

### Phase 2: Backend Endpoint Verification

1. **Authentication Endpoint Test** (Public)
   ```bash
   POST http://localhost:8080/auth/login
   Content-Type: application/json
   
   {
     "email": "test@voixmail.com",
     "password": "Test123!@"
   }
   ```
   Expected: `{ "access_token": "eyJ...", "token_type": "Bearer" }`

2. **Session Creation Endpoint Test** (Protected)
   ```bash
   POST http://localhost:8080/v1/sessions
   Authorization: Bearer {access_token_from_step1}
   Content-Type: application/json
   
   {
     "tenant_id": "{tenant_id_from_jwt}",
     "user_id": "test@voixmail.com",
     "channel": "voice",
     "metadata": {
       "client": "vnova-premium-web",
       "version": "1.0.0"
     }
   }
   ```
   Expected: 
   ```json
   {
     "session_id": "550e8400-e29b-41d4-a716-446655440000",
     "tenant_id": "{tenant_id}",
     "created_at": "2026-04-10T10:30:00Z",
     "correlation_id": "{UUID}",
     "status": "ACTIVE"
   }
   ```
   
   If getting **401 Unauthorized**: JWT token is missing or invalid
   If getting **400 Bad Request**: Request body validation failed
   If getting **500 Internal Server Error**: Check backend logs for errors

3. **Send Turn Endpoint Test** (Protected, requires session_id)
   ```bash
   POST http://localhost:8080/v1/turns
   Authorization: Bearer {access_token}
   X-Correlation-ID: {UUID}
   Content-Type: application/json
   
   {
     "session_id": "{session_id_from_session_creation}",
     "input_type": "TEXT",
     "input_content": "What products do you have?",
     "metadata": {
       "device": "web_browser",
       "channel": "voice_assistant_gui"
     }
   }
   ```

### Phase 3: Voice Assistant Flow Test

1. **Navigate to Home Page After Login**
   - Should see Voice Assistant UI on the right side
   - Microphone icon should be visible

2. **Click Microphone Button**
   - Say: "Show me your products"
   - Expected: Browser captures audio, sends transcript to backend
   - Backend should process via AI Platform and return action
   - Voice Assistant should execute action (show products) or respond with voice

3. **Verify Processing Flow**
   - Browser Console (F12 > Console) should show:
     ```
     Starting speech recognition...
     Transcript received: "show me your products"
     Analyzing command...
     Session created successfully: {session_id}
     ```

---

## 3. Architecture Compliance Validation

### Three-Layer Architecture Design

#### **Layer 1: Core Platform (Control Plane)**
- **Purpose**: Stateless orchestration, session management, tenant isolation, decision authority
- **Technology**: Spring Boot 3.3.0, Java 21, Reactive R2DBC
- **Port**: 8080
- **Key Endpoints**:
  - `/auth/**` - Authentication (login, register)
  - `/v1/sessions` - Session creation/management
  - `/v1/turns` - Conversation turn submission
- **Responsibilities**:
  - ✅ JWT authentication and tenant validation
  - ✅ Session lifecycle management
  - ✅ Request routing to AI Platform
  - ✅ Response aggregation from Execution Layer

#### **Layer 2: AI Platform (Reasoning Layer)**
- **Purpose**: Intent detection, conversation flow, action determination
- **Technology**: LLM-based (GPT-4, Claude, etc.)
- **Key Responsibility**: Convert user input → structured action intent
- **API Contract**:
  - Input: (user_transcript, session_context, conversation_history)
  - Output: `ActionEnum` + `ActionParameters`
  - Example: `{action: "PRODUCT_SEARCH", params: {query: "electronics"}}`

#### **Layer 3: Execution Layer (Deterministic Action Execution)**
- **Purpose**: Execute approved actions without decision-making
- **Technology**: Spring Boot microservice or Lambda functions
- **Current State**: Fake Ecommerce Backend (simulation for testing)
- **Key Constraint**: **ZERO business logic** - only execution
- **Endpoints**:
  - `/api/execution/products` - Product catalog
  - `/api/execution/cart/add` - Add to cart
  - `/api/execution/orders/create` - Create order
  - `/api/execution/checkout` - Process checkout

### Compliance Checklist

#### ✅ **Layer Separation**
- [ ] Core Platform (**no** direct product database access)
- [ ] AI Platform (separate service/API from Core)
- [ ] Execution Layer (handles **only** e-commerce operations)

#### ✅ **Data Flow Integrity**
- [ ] User Input → Core Platform → AI Platform → Action Decision
- [ ] Action + SessionID → Core Platform → Execution Layer
- [ ] **No** direct AI-to-Execution communication
- [ ] **No** Core Platform business logic (only orchestration)

#### ✅ **Security & Isolation**
- [ ] Multi-tenant isolation enforced at Core Platform level
- [ ] JWT authentication on protected endpoints
- [ ] Session-based action tracking
- [ ] Correlation IDs for distributed tracing

---

## 4. Debugging Common Issues

### Issue: "No active conversation session. Please log in."

**Root Cause Analysis**:
1. Session creation endpoint returned error
2. Session ID not extracted from response
3. Session ID not saved to localStorage

**Debug Steps**:
```javascript
// In browser console (F12 > Console):
localStorage.getItem('vnova_active_session_id')  // Should return UUID
localStorage.getItem('vnova_auth_token')  // Should return JWT token
```

**Check Backend Logs**:
```bash
# Look for POST /v1/sessions logs
# Check for validation errors in CreateSessionRequest
# Verify database table: public.conversation_sessions exists
```

### Issue: Session Creation Returns 401 Unauthorized

**Root Cause**:
- JWT token is expired or malformed
- Bearer token not included in Authorization header

**Fix**:
```typescript
// Verify in apiHelper.ts:
function authHeaders(): Record<string, string> {
  const token = getAuthToken();
  return {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${token}`  // Must be "Bearer " prefix
  };
}
```

### Issue: Session Creation Returns 400 Bad Request

**Root Cause**:
- CreateSessionRequest validation failed
- tenant_id, user_id, or channel format incorrect

**Fix**:
```json
// Ensure request body matches:
{
  "tenant_id": "550e8400-e29b-41d4-a716-446655440000",  // UUID format
  "user_id": "test@voixmail.com",  // String
  "channel": "voice",  // Must be "voice" or "text"
  "metadata": {...}  // Optional
}
```

---

## 5. End-to-End Voice Assistant Flow

```
┌─────────────────────────────────────────────────────────────────────┐
│                       USER VOICE INTERACTION                        │
└─────────────────────────────────────────────────────────────────────┘
                                 │
                                 ▼
              ┌──────────────────────────────────────┐
              │  Speech Recognition API (Browser)    │
              │  Converts audio → transcript         │
              └──────────────────────────────────────┘
                                 │
                                 ▼
              ┌──────────────────────────────────────┐
              │  Frontend: processCommand()          │
              │  Checks: sessionId exists?           │
              └──────────────────────────────────────┘
                                 │
                    ┌────────────┴────────────┐
                    │ NO SESSION              │ HAS SESSION
                    ▼                         ▼
        ╔═══════════════════╗     ┌──────────────────────────┐
        ║  ERROR SHOWN      ║     │ assistantService.sendTurn() │
        ║ "Please log in"   ║     └──────────────────────────┘
        ╚═══════════════════╝                  │
                                               ▼
                                ┌──────────────────────────────┐
                                │  Core Platform /v1/turns     │
                                │  - Validate JWT              │
                                │  - Validate session          │
                                │  - Pass to AI Platform       │
                                └──────────────────────────────┘
                                               │
                                               ▼
                                ┌──────────────────────────────┐
                                │  AI Platform                 │
                                │  - Intent Detection          │
                                │  - Action Determination      │
                                │  Returns: ActionEnum         │
                                └──────────────────────────────┘
                                               │
                                               ▼
                                ┌──────────────────────────────┐
                                │  Execution Layer             │
                                │  /api/execution/{action}     │
                                │  - Execute Action Only       │
                                │  - Return Results            │
                                └──────────────────────────────┘
                                               │
                                               ▼
                                ┌──────────────────────────────┐
                                │  Frontend: Execute Intent    │
                                │  - Update UI                 │
                                │  - Play TTS Audio (if any)   │
                                │  - Display Response          │
                                └──────────────────────────────┘
```

---

## 6. Browser DevTools Inspection

### Console Tab (F12 > Console)
- Watch for error messages during login
- Look for "Session initialization failed: ..."
- Check for "Initiating session creation..." logs

### Network Tab (F12 > Network)
- Search for `sessions` request
- Verify POST /v1/sessions request
- Check Response tab for actual JSON response
- Check Status code: should be 201 Created

### Application Tab (F12 > Application)
- Local Storage: verify tokens and sessionId
- Session Storage: check for any cached data
- Cookies: verify secure cookies (if any)

### Sources Tab (F12 > Sources)
- Set breakpoint in VoiceAssistant.tsx at line where sessionId is checked
- Debug value of sessionId variable
- Step through execution to understand flow

---

## 7. Testing Commands

### Test Login to Get JWT Token
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "test@voixmail.com",
    "password": "Test123!@"
  }' | jq '.access_token' | tr -d '"' > token.txt
```

### Test Session Creation with JWT
```bash
curl -X POST http://localhost:8080/v1/sessions \
  -H "Authorization: Bearer $(cat token.txt)" \
  -H "Content-Type: application/json" \
  -d '{
    "tenant_id": "550e8400-e29b-41d4-a716-446655440000",
    "user_id": "test@voixmail.com",
    "channel": "voice"
  }' | jq .
```

### Test Send Turn
```bash
curl -X POST http://localhost:8080/v1/turns \
  -H "Authorization: Bearer $(cat token.txt)" \
  -H "Content-Type: application/json" \
  -d '{
    "session_id": "550e8400-e29b-41d4-a716-446655440000",
    "input_type": "TEXT",
    "input_content": "Show me laptops"
  }' | jq .
```

---

## 8. Next Steps

1. **Test Session Creation Flow**
   - Go to http://localhost:5176
   - Login with test account
   - Check if sessionId appears in localStorage
   - Check browser console for error messages

2. **If Session Creation Fails**
   - Note the exact error message from login screen
   - Check backend logs for POST /v1/sessions errors
   - Verify JWT token is valid (decode at jwt.io)
   - Verify database table exists: `select * from public.conversation_sessions;`

3. **If Session Creation Succeeds**
   - Click microphone icon and test voice assistant
   - Say: "What products do you have?"
   - Verify transcript processing and response

4. **Validate Architecture Compliance**
   - Verify no direct access from Frontend to Execution Layer
   - Verify Core Platform acts as sole orchestrator
   - Verify AI Platform integrates properly
   - Check that Execution Layer only executes actions

---

## 9. Important URLs Reference

| Service | URL | Purpose |
|---------|-----|---------|
| Frontend | http://localhost:5176 | Web UI with voice assistant |
| Backend Core | http://localhost:8080 | Session mgmt & orchestration |
| Backend Health | http://localhost:8080/actuator/health | Service health check |
| API Docs | http://localhost:8080/swagger-ui.html | API documentation |
| Products API | http://localhost:8080/api/execution/products | Execution layer |
| Auth Endpoint | http://localhost:8080/auth/login | Get JWT token |
| Session Endpoint | http://localhost:8080/v1/sessions | Create session |
| Turns Endpoint | http://localhost:8080/v1/turns | Send conversation turn |

---

## 10. Troubleshooting Checklist

- [ ] Frontend is running (`npm run dev` in frontend folder)
- [ ] Backend is running (`./mvnw spring-boot:run` with SERVER_PORT=8080)
- [ ] PostgreSQL is accessible at 103.86.177.181:5435
- [ ] firewall/network allows localhost connections
- [ ] CORS is properly configured (check for CORS errors in Network tab)
- [ ] JWT token is valid (not expired, correct format)
- [ ] Session creation endpoint is protected by JWT (should deny unauthenticated requests)
- [ ] Database migration completed successfully
- [ ] No port conflicts (verify with `netstat -ano | findstr :8080` on Windows)
