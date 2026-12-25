import axios from 'axios';
import {
  clearTokens,
  getAccessToken,
  getRefreshToken,
  notifySessionRefreshed,
  notifyUnauthorized,
  setTokens,
} from '../utils/tokenStorage';
import { extractApiError } from '../utils/errorUtils';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api/v1';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
});

let refreshPromise = null;

function isAuthEndpoint(url = '') {
  return (
    url.includes('/auth/login') ||
    url.includes('/auth/register') ||
    url.includes('/auth/refresh')
  );
}

async function performTokenRefresh(refreshToken) {
  // Use a clean axios call (outside apiClient interceptors) to prevent infinite 401 recursion.
  const response = await axios.post(
    `${API_BASE_URL}/auth/refresh`,
    { refreshToken },
    {
      timeout: 15000,
      headers: { 'Content-Type': 'application/json' },
    },
  );
  return response.data?.data ?? null;
}

apiClient.interceptors.request.use(
  (config) => {
    const token = getAccessToken();
    if (token) {
      config.headers = config.headers || {};
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error),
);

apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error.response?.status;
    const originalRequest = error.config || {};
    const requestUrl = originalRequest.url || '';

    if (status === 401 && !isAuthEndpoint(requestUrl)) {
      const currentRefreshToken = getRefreshToken();

      if (currentRefreshToken && !originalRequest._retry) {
        originalRequest._retry = true;
        try {
          if (!refreshPromise) {
            refreshPromise = performTokenRefresh(currentRefreshToken).finally(() => {
              refreshPromise = null;
            });
          }
          const refreshed = await refreshPromise;
          if (!refreshed?.accessToken) {
            throw new Error('Refresh response did not include an access token');
          }

          setTokens({
            accessToken: refreshed.accessToken,
            refreshToken: refreshed.refreshToken,
          });
          notifySessionRefreshed(refreshed);

          originalRequest.headers = originalRequest.headers || {};
          originalRequest.headers.Authorization = `Bearer ${refreshed.accessToken}`;
          return apiClient(originalRequest);
        } catch (refreshError) {
          clearTokens();
          notifyUnauthorized({ reason: 'expired' });
          refreshError.normalized = extractApiError(refreshError, 'Your session has expired. Please sign in again.');
          return Promise.reject(refreshError);
        }
      }

      if (getAccessToken() || currentRefreshToken) {
        clearTokens();
        notifyUnauthorized({ reason: 'expired' });
      }
    }

    error.normalized = extractApiError(error);
    return Promise.reject(error);
  },
);

export function unwrapApiResponse(response) {
  return response.data?.data ?? null;
}
