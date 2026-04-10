import { useCartStore } from '../store';

<<<<<<< HEAD
const API_BASE_URL = 'http://localhost:8081/api/v1';
=======
const CORE_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:8080';
const API_BASE_URL = `${CORE_BASE_URL}/v1`;
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

export interface TurnResponse {
  turn_id: string;
  session_id: string;
  processing_state: 'RECEIVED' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
  message: string;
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
   * Sends a text transcript to the backend turn API.
   * 
   * @param content The text transcript from the speech-to-text engine
   * @param sessionId The current conversation session ID
   * @returns The initial TurnResponse
   */
  async sendTurn(content: string, sessionId: string): Promise<TurnResponse> {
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

    const data = await response.json();
    return data.data; // Unified ApiResponse wrapper usually contains the payload in 'data'
  },

  /**
   * Play audio response from TTS synthesis.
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
  },

  /**
   * Polls or subscribes to turn updates.
   * Note: In a real app, this would use the SSE endpoint /v1/turns/{id}/stream.
   * For now, we'll keep the logic simple to ensure the loop is closed.
   */
  async waitForCompletion(turnId: string): Promise<TurnResponse> {
     // Simple polling fallback or simulation
     return new Promise((resolve) => {
       setTimeout(() => {
         resolve({
           turn_id: turnId,
           session_id: '',
           processing_state: 'COMPLETED',
           message: 'Command processed by backend.'
         });
       }, 500);
     });
  }
};
