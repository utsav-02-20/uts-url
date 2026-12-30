import { apiClient, unwrapApiResponse } from './apiClient';

export const urlService = {
  async createUrl(payload, idempotencyKey) {
    const headers = idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : undefined;
    const response = await apiClient.post('/urls', payload, { headers });
    return {
      data: unwrapApiResponse(response),
      replayed: response.headers?.['idempotent-replay'] === 'true',
    };
  },

  async listUrls(params = {}) {
    const response = await apiClient.get('/urls', { params });
    return unwrapApiResponse(response);
  },

  async getUrlDetails(id) {
    const response = await apiClient.get(`/urls/${id}`);
    return unwrapApiResponse(response);
  },

  async updateUrl(id, payload) {
    const response = await apiClient.patch(`/urls/${id}`, payload);
    return unwrapApiResponse(response);
  },

  async deleteUrl(id) {
    await apiClient.delete(`/urls/${id}`);
  },

  async getUrlAnalytics(id, params = {}) {
    const response = await apiClient.get(`/urls/${id}/analytics`, { params });
    return unwrapApiResponse(response);
  },
};
