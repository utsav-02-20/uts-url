import axios from 'axios';
import { clearAccessToken, getAccessToken, notifyUnauthorized } from '../utils/tokenStorage';
import { extractApiError } from '../utils/errorUtils';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use(
  (config) => {
    const token = getAccessToken();
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error),
);

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const requestUrl = error.config?.url || '';
    const isAuthCredentialEndpoint =
      requestUrl.includes('/auth/login') || requestUrl.includes('/auth/register');

    if (status === 401 && !isAuthCredentialEndpoint && getAccessToken()) {
      clearAccessToken();
      notifyUnauthorized();
    }

    const normalizedError = extractApiError(error);
    error.normalized = normalizedError;
    return Promise.reject(error);
  },
);

export function unwrapApiResponse(response) {
  return response.data?.data ?? null;
}
