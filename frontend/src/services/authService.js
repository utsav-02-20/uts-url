import { apiClient, unwrapApiResponse } from './apiClient';

export const authService = {
  async register(payload) {
    const response = await apiClient.post('/auth/register', payload);
    return unwrapApiResponse(response);
  },

  async login(payload) {
    const response = await apiClient.post('/auth/login', payload);
    return unwrapApiResponse(response);
  },

  async refresh(refreshToken) {
    const response = await apiClient.post('/auth/refresh', { refreshToken });
    return unwrapApiResponse(response);
  },

  async logout(refreshToken) {
    await apiClient.post('/auth/logout', { refreshToken });
  },

  async getCurrentUser() {
    const response = await apiClient.get('/auth/me');
    return unwrapApiResponse(response);
  },
};
