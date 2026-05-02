import { useCartStore } from '../store';

const CORE_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:3000';
const API_BASE_URL = `${CORE_BASE_URL}/v1`;
const SSE_TIMEOUT_MS = 60000;
const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;

export interface QueuedTurnResponse {
  turn_id: string;
  status: 'QUEUED';
}

export interface TurnStreamEvent {
  turn_id: string;
  event_type: 'TURN_PROCESSING' | 'TURN_COMPLETED' | 'TURN_FAILED' | 'TURN_ACTION_REQUIRED';
  message: string;
  data?: any;
  timestamp: string;
}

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

export const assistantService = {
  async parseErrorResponse(response: Response): Promise<string> {
    const rawText = await response.text();

    if (!rawText) {
      return response.statusText;
    }

    try {
      const parsed = JSON.parse(rawText);
      return (
        parsed?.error?.message
        || parsed?.message
        || parsed?.error?.errorCode
        || rawText
      );
    } catch {
      return rawText;
    }
  },

  isUuid(value: string | null | undefined): value is string {
    return !!value && UUID_PATTERN.test(value);
  },

  getApiBaseUrl(): string {
    return CORE_BASE_URL;
  },

  async createSession(tenantId: string, userId: string, channel = 'voice'): Promise<string> {
    const token = useCartStore.getState().token;
    if (!token) {
      throw new Error('Authentication token not found. Please log in first.');
    }

    const response = await fetch(`${API_BASE_URL}/sessions`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({
        tenant_id: tenantId,
        user_id: userId,
        channel,
        metadata: {
          device: 'web_browser',
          platform: 'voice_assistant_gui',
        },
      }),
    });

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(`Failed to create session: ${errorText || response.statusText}`);
    }

    const data = await response.json();
    const sessionId = data?.data?.session_id || data?.session_id || data?.sessionId;
    if (!sessionId) {
      throw new Error('No session_id received from server');
    }

    useCartStore.getState().setSessionId(sessionId);
    return sessionId;
  },

  async ensureSession(): Promise<string> {
    const store = useCartStore.getState();
    const activeSessionId = store.sessionId || localStorage.getItem('vnova_active_session_id');
    if (this.isUuid(activeSessionId)) {
      return activeSessionId;
    }

    if (activeSessionId) {
      useCartStore.getState().setSessionId(null);
    }

    const user = store.user;
    if (!user) {
      throw new Error('User not authenticated. Please log in first.');
    }

    return this.createSession(user.tenantId, user.userId, 'voice');
  },

  async postTurn(content: string, sessionId: string): Promise<Response> {
    const token = useCartStore.getState().token;

    return fetch(`${API_BASE_URL}/turns`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
        'X-Correlation-ID': crypto.randomUUID(),
      },
      body: JSON.stringify({
        session_id: sessionId,
        input_type: 'TEXT',
        input_content: content,
        metadata: {
          device: 'web_browser',
          channel: 'voice_assistant_gui',
        },
      }),
    });
  },

  async sendTurn(content: string, sessionId: string): Promise<QueuedTurnResponse> {
    let response = await this.postTurn(content, sessionId);

    if (!response.ok) {
      const errorText = await this.parseErrorResponse(response);

      if (response.status >= 500 || response.status === 404) {
        const user = useCartStore.getState().user;
        if (user) {
          useCartStore.getState().setSessionId(null);
          const freshSessionId = await this.createSession(user.tenantId, user.userId, 'voice');
          response = await this.postTurn(content, freshSessionId);
        }
      }

      if (!response.ok) {
        const retryErrorText = await this.parseErrorResponse(response);
        throw new Error(`Failed to send turn: ${retryErrorText || errorText || response.statusText}`);
      }
    }

    const data = await response.json();
    return data.data as QueuedTurnResponse;
  },

  async processTurnAsync(
    content: string,
    sessionId: string,
    onProcessing?: () => void,
  ): Promise<TurnCompletionEvent> {
    const queuedResponse = await this.sendTurn(content, sessionId);
    const turnId = queuedResponse.turn_id;

    if (!turnId) {
      throw new Error('No turn_id received from server');
    }

    return new Promise((resolve, reject) => {
      const eventSource = new EventSource(`${CORE_BASE_URL}/v1/turns/${turnId}/stream`);
      let settled = false;

      const cleanup = () => {
        eventSource.close();
      };

      const timeoutId = setTimeout(() => {
        if (settled) return;
        settled = true;
        cleanup();
        reject(new Error('Turn processing timeout'));
      }, SSE_TIMEOUT_MS);

      eventSource.addEventListener('TURN_PROCESSING', () => {
        if (onProcessing) onProcessing();
      });

      eventSource.addEventListener('TURN_COMPLETED', (event: any) => {
        if (settled) return;
        settled = true;
        clearTimeout(timeoutId);
        cleanup();

        const streamEvent: TurnStreamEvent = JSON.parse(event.data);
        const completionData = streamEvent.data || {};
        resolve({
          event: 'completed',
          streamEvent,
          completionData: {
            intent: completionData.intent,
            action: completionData.action,
            confidence: completionData.confidence,
          },
        });
      });

      eventSource.addEventListener('TURN_FAILED', (event: any) => {
        if (settled) return;
        settled = true;
        clearTimeout(timeoutId);
        cleanup();

        const streamEvent: TurnStreamEvent = JSON.parse(event.data);
        const failureData = streamEvent.data || {};
        resolve({
          event: 'failed',
          streamEvent,
          failureData: {
            failureReason: failureData.failureReason || 'UNKNOWN_ERROR',
            errorMessage: failureData.errorMessage || 'An unknown error occurred',
          },
        });
      });

      eventSource.onerror = () => {
        if (settled) return;
        settled = true;
        clearTimeout(timeoutId);
        cleanup();
        reject(new Error('SSE connection failed'));
      };
    });
  },

  async getAudioUrl(turnId: string): Promise<string> {
    return `${CORE_BASE_URL}/v1/voice/output/${turnId}`;
  },

  async registerInterruption(sessionId: string, turnId: string): Promise<void> {
    const token = useCartStore.getState().token;

    try {
      await fetch(`${CORE_BASE_URL}/v1/sessions/${sessionId}/interrupt/${turnId}`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`,
        },
        body: JSON.stringify({ reason: 'USER_SPEECH_DETECTED' }),
      });
    } catch (error) {
      console.error('Error registering interruption:', error);
    }
  },
};
