<<<<<<< HEAD
const API_URL = 'http://localhost:8081/auth';

export const authService = {
  login: async (email: string, password: string) => {
    const response = await fetch(`${API_URL}/login`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ email, password }),
    });

    if (!response.ok) {
      if (response.status === 401) {
        throw new Error('Invalid email or password');
      }
      throw new Error('An error occurred during login');
    }

    return response.json();
  },

  register: async (email: string, phone: string, password: string) => {
    const response = await fetch(`${API_URL}/register`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ email, phone, password }),
    });

    if (!response.ok) {
      if (response.status === 400) {
        throw new Error('Registration failed. Email might already exist.');
      }
      throw new Error('An error occurred during registration');
    }

    return response.json();
  },

  parseJwt: (token: string) => {
    try {
      return JSON.parse(atob(token.split('.')[1]));
    } catch (e) {
      return null;
    }
  }
};
=======
import { AUTH_API_URL } from './api';

export interface AuthResponse {
  access_token: string;
  token_type: string;
  expires_in: number;
}

export interface JwtClaims {
  user_id: string;
  tenant_id: string;
  email: string;
  roles: string[];
  exp?: number;
}

async function readErrorMessage(response: Response, fallbackMessage: string): Promise<string> {
  if (response.status === 401) {
    return 'Invalid email or password';
  }

  if (response.status === 409) {
    return 'An account with this email already exists';
  }

  if (response.status === 400) {
    return 'Please check the form details and try again';
  }

  try {
    const data = await response.json();
    const message = data?.error?.message || data?.message;
    return typeof message === 'string' && message.trim() ? message : fallbackMessage;
  } catch {
    return fallbackMessage;
  }
}

function decodeBase64Url(value: string): string {
  const normalized = value.replace(/-/g, '+').replace(/_/g, '/');
  const padded = normalized.padEnd(Math.ceil(normalized.length / 4) * 4, '=');
  return atob(padded);
}

export const authService = {
  login: async (email: string, password: string): Promise<AuthResponse> => {
    const response = await fetch(`${AUTH_API_URL}/login`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ email: email.trim(), password }),
    });

    if (!response.ok) {
      throw new Error(await readErrorMessage(response, 'An error occurred during login'));
    }

    return response.json();
  },

  register: async (email: string, phone: string, password: string): Promise<AuthResponse> => {
    const response = await fetch(`${AUTH_API_URL}/register`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ email: email.trim(), phone: phone.trim(), password }),
    });

    if (!response.ok) {
      throw new Error(await readErrorMessage(response, 'An error occurred during registration'));
    }

    return response.json();
  },

  parseJwt: (token: string): JwtClaims | null => {
    try {
      const [, payload] = token.split('.');
      if (!payload) {
        return null;
      }

      return JSON.parse(decodeBase64Url(payload));
    } catch {
      return null;
    }
  },

  isTokenExpired: (token: string) => {
    const claims = authService.parseJwt(token);
    if (!claims?.exp) {
      return true;
    }

    return claims.exp * 1000 <= Date.now();
  },
};
>>>>>>> 1b4c04cf6278c70ff5be3dd147fb49558fa5f2d8
