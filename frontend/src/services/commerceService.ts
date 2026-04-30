import { useCartStore } from '../store';

const EXECUTION_BASE_URL = import.meta.env.VITE_EXECUTION_BASE_URL || 'http://localhost:8083/api/execution/commerce';

type ExecutionResponse<T = unknown> = {
  success: boolean;
  data?: T;
  error?: string;
  message?: string;
  metadata?: Record<string, unknown>;
};

type ExecutionAction = 'ADD_TO_CART' | 'REMOVE_FROM_CART' | 'CHECKOUT' | 'SEARCH_PRODUCTS';

function ensureSessionId(): string {
  const { sessionId, setSessionId } = useCartStore.getState();
  if (sessionId) {
    return sessionId;
  }

  const guestSessionId = `guest-${crypto.randomUUID()}`;
  setSessionId(guestSessionId);
  return guestSessionId;
}

async function executeAction<T>(action: ExecutionAction, payload: Record<string, unknown>, sessionId?: string): Promise<ExecutionResponse<T>> {
  const effectiveSessionId = sessionId || ensureSessionId();
  const response = await fetch(`${EXECUTION_BASE_URL}/execute-action`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({
      action,
      payload,
      session_id: effectiveSessionId,
    }),
  });

  if (!response.ok) {
    const errorText = await response.text();
    throw new Error(errorText || `Commerce action failed: ${response.statusText}`);
  }

  return response.json();
}

function buildTestPaymentToken(): string {
  const tokenBody = crypto.randomUUID().replace(/-/g, '').slice(0, 12);
  return `test_${tokenBody}`;
}

export const commerceService = {
  async addToCart(productId: string, quantity: number, sessionId?: string) {
    return executeAction('ADD_TO_CART', { productId, quantity }, sessionId);
  },

  async removeFromCart(productId: string, sessionId?: string) {
    return executeAction('REMOVE_FROM_CART', { productId }, sessionId);
  },

  async checkout(sessionId?: string, paymentToken?: string) {
    return executeAction<{ session_id?: string; order?: { order_id?: string; orderId?: string } }>(
      'CHECKOUT',
      { paymentToken: paymentToken || buildTestPaymentToken() },
      sessionId,
    );
  },

  async createOrder(checkoutSessionId: string, paymentToken?: string) {
    const token = paymentToken || buildTestPaymentToken();
    const response = await fetch(`${EXECUTION_BASE_URL}/orders`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        checkoutSessionId,
        paymentToken: token,
      }),
    });

    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(errorText || `Order creation failed: ${response.statusText}`);
    }

    return response.json();
  },

  async getOrderStatus(orderId: string) {
    const response = await fetch(`${EXECUTION_BASE_URL}/orders/${orderId}/status`);
    if (!response.ok) {
      const errorText = await response.text();
      throw new Error(errorText || `Order status failed: ${response.statusText}`);
    }

    return response.json();
  },
};
