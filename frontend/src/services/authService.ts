const CORE_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:3000';
const API_URL = `${CORE_BASE_URL}/auth`;

function parseJwt(token: string) {
  try {
    return JSON.parse(atob(token.split('.')[1]));
  } catch {
    return null;
  }
}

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
    let response: Response;
    try {
      response = await fetch(`${API_URL}/register`, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ email, phone, password }),
      });
    } catch {
      throw new Error(`Unable to reach the server at ${CORE_BASE_URL}. Check that the backend is running.`);
    }

    if (!response.ok) {
      if (response.status === 409) {
        throw new Error('An account with this email already exists.');
      }
      if (response.status === 400) {
        throw new Error('Registration failed. Please check the entered details.');
      }
      throw new Error('An error occurred during registration');
    }

    return response.json();
  },

  parseJwt,

  isTokenExpired: (token: string) => {
    const claims = parseJwt(token);
    if (!claims?.exp) {
      return true;
    }
    return Date.now() >= claims.exp * 1000;
  },
};
