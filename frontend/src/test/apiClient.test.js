import { describe, expect, it, vi } from 'vitest';
import { apiClient, unwrapApiResponse } from '../services/apiClient';
import { extractApiError } from '../utils/errorUtils';
import { getAccessToken, onUnauthorized, setAccessToken } from '../utils/tokenStorage';

describe('apiClient and errorUtils', () => {
  it('attaches Authorization header when an access token exists in memory', () => {
    setAccessToken('abc.def.ghi');
    const interceptor = apiClient.interceptors.request.handlers[0].fulfilled;
    const config = interceptor({ headers: {} });
    expect(config.headers.Authorization).toBe('Bearer abc.def.ghi');
  });

  it('clears token and notifies listeners on 401 for protected endpoints only', async () => {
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
    expect(listener).toHaveBeenCalledTimes(1);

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
