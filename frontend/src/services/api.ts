const rawApiBaseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:3000';

export const API_BASE_URL = rawApiBaseUrl.replace(/\/$/, '');
export const API_V1_BASE_URL = `${API_BASE_URL}/api/v1`;
export const AUTH_API_URL = `${API_V1_BASE_URL}/auth`;
