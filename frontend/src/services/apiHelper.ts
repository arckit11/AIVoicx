/**
 * Centralized API helper that attaches JWT bearer tokens for authenticated requests.
 * 
 * For public endpoints (products, orders), use plain fetch.
 * For protected endpoints (sessions, turns, voice), use these helpers.
 */

<<<<<<< HEAD
const API_BASE_URL = 'http://localhost:8081';
=======
const API_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:8080';
>>>>>>> 536ad31bf62081e42ee0a5bfe7b8547434a5158d

function getAuthToken(): string | null {
  return localStorage.getItem('vnova_auth_token');
}

function authHeaders(): Record<string, string> {
  const token = getAuthToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
  };
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }
  return headers;
}

/**
 * Make an authenticated GET request.
 */
export async function authGet<T>(path: string): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: 'GET',
    headers: authHeaders(),
  });

  if (response.status === 401) {
    // Token expired or invalid — clear auth state
    localStorage.removeItem('vnova_auth_token');
    localStorage.removeItem('vnova_auth_user');
    throw new Error('Session expired. Please log in again.');
  }

  if (!response.ok) {
    let errorDetail = '';
    try {
      const errorBody = await response.json();
      errorDetail = JSON.stringify(errorBody);
    } catch (e) {
      errorDetail = response.statusText;
    }
    throw new Error(`API error: ${response.status} ${response.statusText} - ${errorDetail}`);
  }

  return response.json();
}

/**
 * Make an authenticated POST request.
 */
export async function authPost<T>(path: string, body?: unknown): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: 'POST',
    headers: authHeaders(),
    body: body ? JSON.stringify(body) : undefined,
  });

  if (response.status === 401) {
    localStorage.removeItem('vnova_auth_token');
    localStorage.removeItem('vnova_auth_user');
    throw new Error('Session expired. Please log in again.');
  }

  if (!response.ok) {
    let errorDetail = '';
    try {
      const errorBody = await response.json();
      errorDetail = JSON.stringify(errorBody);
    } catch (e) {
      errorDetail = response.statusText;
    }
    throw new Error(`API error: ${response.status} ${response.statusText} - ${errorDetail}`);
  }

  return response.json();
}

/**
 * Make an authenticated multipart POST request (for voice/file uploads).
 */
export async function authPostMultipart<T>(path: string, formData: FormData): Promise<T> {
  const token = getAuthToken();
  const headers: Record<string, string> = {};
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }
  // Don't set Content-Type — browser sets it with boundary for multipart

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method: 'POST',
    headers,
    body: formData,
  });

  if (response.status === 401) {
    localStorage.removeItem('vnova_auth_token');
    localStorage.removeItem('vnova_auth_user');
    throw new Error('Session expired. Please log in again.');
  }

  if (!response.ok) {
    throw new Error(`API error: ${response.status} ${response.statusText}`);
  }

  return response.json();
}
