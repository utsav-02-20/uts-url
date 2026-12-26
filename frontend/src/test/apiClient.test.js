import axios from 'axios';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { apiClient, unwrapApiResponse } from '../services/apiClient';
import { extractApiError } from '../utils/errorUtils';
import {
  getAccessToken,
  getRefreshToken,
  onSessionRefreshed,
  onUnauthorized,
  setAccessToken,
  setTokens,
} from '../utils/tokenStorage';

afterEach(() => {
  vi.restoreAllMocks();
});

describe('apiClient and errorUtils', () => {
  it('attaches Authorization header when an access token exists in memory', () => {
    setAccessToken('abc.def.ghi');
    const interceptor = apiClient.interceptors.request.handlers[0].fulfilled;
    const config = interceptor({ headers: {} });
    expect(config.headers.Authorization).toBe('Bearer abc.def.ghi');
  });

  it('clears tokens and notifies listeners on 401 when no refresh token is available', async () => {
    const listener = vi.fn();
    const unsubscribe = onUnauthorized(listener);
    const rejectedHandler = apiClient.interceptors.response.handlers[0].rejected;

    setAccessToken('expired-token');
    await expect(
      rejectedHandler({
        config: { url: '/urls' },
        response: { status: 401, data: { error: { code: 'UNAUTHORIZED', message: 'Expired' } } },
      }),
    ).rejects.toMatchObject({
      normalized: { code: 'UNAUTHORIZED', message: 'Expired', status: 401 },
    });

    expect(getAccessToken()).toBeNull();
    expect(listener).toHaveBeenCalledWith({ reason: 'expired' });

    setAccessToken('keep-me');
    await expect(
      rejectedHandler({
        config: { url: '/auth/login' },
        response: { status: 401, data: { error: { code: 'UNAUTHORIZED', message: 'Bad creds' } } },
      }),
    ).rejects.toBeDefined();

    expect(getAccessToken()).toBe('keep-me');
    expect(listener).toHaveBeenCalledTimes(1);
    unsubscribe();
  });

  it('rotates tokens via single-flight refresh and replays the original request on 401', async () => {
    const refreshedListener = vi.fn();
    const unsubscribe = onSessionRefreshed(refreshedListener);
    const rejectedHandler = apiClient.interceptors.response.handlers[0].rejected;

    setTokens({ accessToken: 'old-access', refreshToken: 'old-refresh' });

    const refreshPostSpy = vi.spyOn(axios, 'post').mockResolvedValue({
      data: {
        success: true,
        data: {
          accessToken: 'new-access',
          refreshToken: 'new-refresh',
          user: { id: 1, email: 'alice@example.com' },
        },
      },
    });
    const originalAdapter = apiClient.defaults.adapter;
    apiClient.defaults.adapter = vi.fn(async (config) => ({
      data: { success: true, data: { ok: true, auth: config.headers.Authorization } },
      status: 200,
      statusText: 'OK',
      headers: {},
      config,
    }));

    try {
      const response = await rejectedHandler({
        config: { url: '/urls', method: 'get', headers: {} },
        response: { status: 401 },
      });

      expect(refreshPostSpy).toHaveBeenCalledTimes(1);
      expect(getAccessToken()).toBe('new-access');
      expect(getRefreshToken()).toBe('new-refresh');
      expect(refreshedListener).toHaveBeenCalledTimes(1);
      expect(response.data.data).toEqual({ ok: true, auth: 'Bearer new-access' });
    } finally {
      apiClient.defaults.adapter = originalAdapter;
      unsubscribe();
    }
  });

  it('clears both tokens and emits expired when refresh fails', async () => {
    const listener = vi.fn();
    const unsubscribe = onUnauthorized(listener);
    const rejectedHandler = apiClient.interceptors.response.handlers[0].rejected;

    setTokens({ accessToken: 'old-access', refreshToken: 'revoked-refresh' });
    vi.spyOn(axios, 'post').mockRejectedValue({
      response: { status: 401, data: { error: { code: 'UNAUTHORIZED', message: 'Revoked' } } },
    });

    await expect(
      rejectedHandler({
        config: { url: '/urls', method: 'get', headers: {} },
        response: { status: 401 },
      }),
    ).rejects.toBeDefined();

    expect(getAccessToken()).toBeNull();
    expect(getRefreshToken()).toBeNull();
    expect(listener).toHaveBeenCalledWith({ reason: 'expired' });
    unsubscribe();
  });

  it('extracts backend validation and network errors consistently', () => {
    expect(
      extractApiError({
        response: {
          status: 400,
          data: {
            error: {
              code: 'VALIDATION_ERROR',
              message: 'Invalid URL',
              fieldErrors: { originalUrl: 'Must be http or https' },
            },
          },
        },
      }),
    ).toEqual({
      code: 'VALIDATION_ERROR',
      message: 'Invalid URL',
      status: 400,
      fieldErrors: { originalUrl: 'Must be http or https' },
    });

    expect(extractApiError({ request: {} })).toEqual({
      code: 'NETWORK_ERROR',
      message: 'Unable to reach the server. Please check your connection.',
      status: null,
      fieldErrors: null,
    });
  });

  it('unwraps backend ApiResponse payloads safely', () => {
    expect(unwrapApiResponse({ data: { success: true, data: { id: 7 } } })).toEqual({ id: 7 });
    expect(unwrapApiResponse({ data: {} })).toBeNull();
  });
});
