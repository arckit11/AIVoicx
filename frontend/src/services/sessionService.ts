import { authPost } from './apiHelper';

export interface CreateSessionResponse {
  session_id: string;
  tenant_id: string;
  user_id: string;
  status: string;
}

export const sessionService = {
  /**
   * Creates a new conversation session for the authenticated user.
   */
  async createSession(tenantId: string, userId: string, channel: 'voice' | 'text' = 'voice'): Promise<CreateSessionResponse> {
    try {
      console.log('Creating new conversation session...', { tenantId, userId, channel });
      const response = await authPost<CreateSessionResponse>('/v1/sessions', {
        tenant_id: tenantId,
        user_id: userId,
        channel: channel,
        metadata: {
          client: 'vnova-premium-web',
          version: '1.0.0'
        }
      });
      console.log('Session created:', response.session_id);
      return response;
    } catch (error) {
      console.error('Failed to create session:', error);
      throw error;
    }
  }
};
