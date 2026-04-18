import { useCartStore } from '../store';

<<<<<<< HEAD
const API_BASE_URL = 'http://localhost:8081/api/v1';
=======
const CORE_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:8080';
const API_BASE_URL = `${CORE_BASE_URL}/v1`;
<<<<<<< HEAD
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d
=======
const SSE_TIMEOUT_MS = 60000; // 60 seconds
>>>>>>> acf23970f9e98c197cb1c821674e7b09b2c43b4c

/**
 * Immediate response from POST /v1/turns (202 Accepted).
 * Processing happens asynchronously; check SSE stream for results.
 */
export interface QueuedTurnResponse {
  turn_id: string;
  status: 'QUEUED';
}

/**
 * SSE stream event payload for turn updates.
 */
export interface TurnStreamEvent {
  turn_id: string;
  event_type: 'TURN_PROCESSING' | 'TURN_RESPONSE_READY' | 'TURN_FAILED' | 'TURN_ACTION_REQUIRED';
  message: string;
  data?: any;
  timestamp: string;
}

/**
 * Result event from turn processing completion or failure.
 */
export interface TurnCompletionEvent {
  event: 'completed' | 'failed';
  streamEvent: TurnStreamEvent;
  completionData?: {
    intent?: string;
    action?: string;
    confidence?: number;
  };
  failureData?: {
    failureReason: string;
    errorMessage: string;
  };
}

/**
 * Legacy interface (kept for backwards compatibility).
 * The new async flow uses QueuedTurnResponse + TurnStreamEvent instead.
 */
export interface TurnResponse {
  turn_id: string;
  session_id?: string;
  processing_state?: 'RECEIVED' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
  message?: string;
  audio_path?: string;
}

export const assistantService = {
  /**
   * Get API base URL for audio streaming.
   */
  getApiBaseUrl(): string {
    return CORE_BASE_URL;
  },

  /**
   * Creates a new conversation session on the backend.
   * Stores the session_id in localStorage and in the Zustand store.
   *
   * @returns The created session ID
   * @throws Error if session creation fails
   */
  async createSession(tenantId: string, userId: string, channel: string = 'voice'): Promise<string> {
    const token = useCartStore.getState().token;
    if (!token) {
      throw new Error('Authentication token not found. Please log in first.');
    }

    const response = await fetch(`${API_BASE_URL}/sessions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`,
      },
      body: JSON.stringify({
        tenant_id: tenantId,
        user_id: userId,
        channel: channel,
        metadata: {
          device: 'web_browser',
          platform: 'voice_assistant_gui'
        }
      }),
    });

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(`Failed to create session: ${errorText || response.statusText}`);
    }

    const data = await response.json();
    const sessionId = data.data?.session_id;
    if (!sessionId) {
      throw new Error('No session_id received from server');
    }

    // Store in both localStorage and Zustand store
    useCartStore.getState().setSessionId(sessionId);
    console.info(`[Session] New session created | session_id=${sessionId}`);
    
    return sessionId;
  },

  /**
   * Initializes or retrieves the active conversation session.
   * If no session exists, creates a new one.
   *
   * @returns The active session ID
   * @throws Error if session initialization fails
   */
  async ensureSession(): Promise<string> {
    const store = useCartStore.getState();
    let activeSessionId = store.sessionId || localStorage.getItem('vnova_active_session_id');

    if (activeSessionId) {
      console.debug(`[Session] Using existing session | session_id=${activeSessionId}`);
      return activeSessionId;
    }

    // No session exists, create a new one
    const user = store.user;
    if (!user) {
      throw new Error('User not authenticated. Please log in first.');
    }

    console.info('[Session] No active session found, creating new one...');
    return await this.createSession(user.tenantId, user.userId, 'voice');
  },

  /**
   * Sends a text transcript to the backend turn API.
   * Returns immediately with { turn_id, status: "QUEUED" }.
   * Processing happens asynchronously; subscribe to SSE stream for results.
   *
   * @param content The text transcript from the speech-to-text engine
   * @param sessionId The current conversation session ID
   * @returns The queued response (202 Accepted)
   */
  async sendTurn(content: string, sessionId: string): Promise<QueuedTurnResponse> {
    const token = useCartStore.getState().token;
    
    const response = await fetch(`${API_BASE_URL}/turns`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`,
        'X-Correlation-ID': crypto.randomUUID(),
      },
      body: JSON.stringify({
        session_id: sessionId,
        input_type: 'TEXT', // Use TEXT for now as speech-to-text happens in browser
        input_content: content,
        metadata: {
          device: 'web_browser',
          channel: 'voice_assistant_gui'
        }
      }),
    });

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(`Failed to send turn: ${errorText || response.statusText}`);
    }

    // Response is wrapped in ApiResponse { success: true, data: { turn_id, status } }
    const data = await response.json();
    return data.data as QueuedTurnResponse;
  },

  /**
   * Complete turn processing flow: initiate → subscribe to SSE → wait for response.
   * 
   * This is the primary entry point for UI components. It:
   * 1. Sends the turn to the backend (returns immediately with turn_id)
   * 2. Subscribes to SSE updates for that turn
   * 3. Waits for TURN_COMPLETED or TURN_FAILED event
   * 4. Returns the completion event with parsed data
   * 
   * The UI component is responsible for:
   * - Calling onProcessing/onCompletion callbacks for UI state
   * - Playing audio if needed
   * - Executing intents based on action type
   * - Handling cleanup (EventSource provided in return value for potential early close)
   * 
   * @param content The text transcript
   * @param sessionId The session ID
   * @returns Promise resolving to TurnCompletionEvent with TurnStreamEvent + parsed data
   * @throws Error if turn creation or SSE connection fails
   */
  async processTurnAsync(
    content: string,
    sessionId: string,
    onProcessing?: () => void
  ): Promise<TurnCompletionEvent & { eventSource?: EventSource }> {
    // Step 1: Initiate turn (returns immediately)
    console.info(`[Turn] Initiating turn processing | session_id=${sessionId}`);
    const queuedResponse = await this.sendTurn(content, sessionId);
    const turnId = queuedResponse.turn_id;

    if (!turnId) {
      throw new Error('No turn_id received from server');
    }

    console.info(`[Turn] Turn queued | turn_id=${turnId}`);

    // Step 2: Subscribe to SSE and wait for completion
    return new Promise((resolve, reject) => {
      const sseUrl = `${CORE_BASE_URL}/v1/turns/${turnId}/stream`;
      console.debug(`[Turn] Subscribing to SSE stream | turn_id=${turnId}`);

      const eventSource = new EventSource(sseUrl);
      let responseReceived = false;
      let timeoutId: ReturnType<typeof setTimeout> | null = null;

      // Helper to clean up resources
      const cleanup = () => {
        if (timeoutId) clearTimeout(timeoutId);
        if (eventSource) {
          try {
            eventSource.close();
          } catch (e) {
            // Ignore close errors
          }
        }
      };

      // Handle TURN_PROCESSING event
      eventSource.addEventListener('TURN_PROCESSING', (event: any) => {
        try {
          JSON.parse(event.data); // Validate JSON but don't store unused variable
          console.debug(`[Turn] Processing started | turn_id=${turnId}`);
          if (onProcessing) {
            onProcessing();
          }
        } catch (error) {
          console.error('[Turn] Failed to parse TURN_PROCESSING event:', error);
        }
      });

      // Handle TURN_COMPLETED event
      eventSource.addEventListener('TURN_COMPLETED', (event: any) => {
        if (responseReceived) return; // Ignore duplicate events
        responseReceived = true;
        cleanup();

        try {
          const streamEvent: TurnStreamEvent = JSON.parse(event.data);
          console.info(`[Turn] Processing completed | turn_id=${turnId}`);

          const completionData = streamEvent.data || {};
          const { intent, action, confidence } = completionData;

          resolve({
            event: 'completed',
            streamEvent,
            completionData: {
              intent,
              action,
              confidence,
            },
            eventSource, // Return for potential cleanup
          });
        } catch (error) {
          console.error('[Turn] Failed to parse TURN_COMPLETED event:', error);
          reject(new Error('Failed to parse completion event'));
        }
      });

      // Handle TURN_FAILED event
      eventSource.addEventListener('TURN_FAILED', (event: any) => {
        if (responseReceived) return; // Ignore duplicate events
        responseReceived = true;
        cleanup();

        try {
          const streamEvent: TurnStreamEvent = JSON.parse(event.data);
          console.error(`[Turn] Processing failed | turn_id=${turnId}`);

          const failureData = streamEvent.data || {};

          resolve({
            event: 'failed',
            streamEvent,
            failureData: {
              failureReason: failureData.failureReason || 'UNKNOWN_ERROR',
              errorMessage: failureData.errorMessage || 'An unknown error occurred',
            },
            eventSource,
          });
        } catch (error) {
          console.error('[Turn] Failed to parse TURN_FAILED event:', error);
          reject(new Error('Failed to parse failure event'));
        }
      });

      // Handle SSE connection errors
      eventSource.onerror = (error: any) => {
        if (responseReceived) return; // Already resolved/rejected
        cleanup();
        console.error('[Turn] SSE connection error:', error);
        reject(new Error('SSE connection failed'));
      };

      // Set timeout for unresponsive server
      timeoutId = setTimeout(() => {
        if (!responseReceived) {
          cleanup();
          console.error('[Turn] Processing timeout (60s) | turn_id=${turnId}');
          reject(new Error('Turn processing timeout'));
        }
      }, SSE_TIMEOUT_MS);

      // Log when connection opens
      eventSource.onopen = () => {
        console.debug(`[Turn] SSE connection established | turn_id=${turnId}`);
      };
    });
  },

  /**
   * Get audio URL for a turn.
   * Backend streams audio from /v1/voice/output/{turnId}
   */
  async getAudioUrl(turnId: string): Promise<string> {
    return `${CORE_BASE_URL}/v1/voice/output/${turnId}`;
  },

  /**
   * Register user interruption (barge-in).
   * Called when user starts speaking while system is responding.
   * 
   * Backend endpoint: POST /v1/sessions/{sessionId}/interrupt/{turnId}
   * with payload: { "reason": "USER_SPEECH_DETECTED" }
   */
  async registerInterruption(sessionId: string, turnId: string): Promise<void> {
    const token = useCartStore.getState().token;
    
    try {
      const response = await fetch(`${CORE_BASE_URL}/v1/sessions/${sessionId}/interrupt/${turnId}`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${token}`,
        },
        body: JSON.stringify({
          reason: 'USER_SPEECH_DETECTED',
        }),
      });

      if (!response.ok) {
        console.error('Failed to register interruption:', response.statusText);
      }
    } catch (error) {
      console.error('Error registering interruption:', error);
    }
  }
};
