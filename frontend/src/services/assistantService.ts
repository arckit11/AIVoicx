import { useCartStore } from '../store';

const CORE_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:3000';
const API_BASE_URL = `${CORE_BASE_URL}/v1`;
const SSE_TIMEOUT_MS = 60000;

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
    const sessionId = data.data?.session_id;
    if (!sessionId) {
      throw new Error('No session_id received from server');
    }

    useCartStore.getState().setSessionId(sessionId);
    return sessionId;
  },

  async ensureSession(): Promise<string> {
    const store = useCartStore.getState();
    const activeSessionId = store.sessionId || localStorage.getItem('vnova_active_session_id');
    if (activeSessionId) {
      return activeSessionId;
    }

    const user = store.user;
    if (!user) {
      throw new Error('User not authenticated. Please log in first.');
    }

    return this.createSession(user.tenantId, user.userId, 'voice');
  },

  async sendTurn(content: string, sessionId: string): Promise<QueuedTurnResponse> {
    const token = useCartStore.getState().token;

    const response = await fetch(`${API_BASE_URL}/turns`, {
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

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(`Failed to send turn: ${errorText || response.statusText}`);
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
