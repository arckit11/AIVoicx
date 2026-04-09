const CORE_BASE_URL = import.meta.env.VITE_CORE_BASE_URL || 'http://localhost:8080';
const API_URL = `${CORE_BASE_URL}/auth`;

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
