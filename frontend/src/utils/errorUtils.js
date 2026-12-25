/**
 * Normalizes Axios and backend ApiResponse errors into a predictable shape for UI components.
 */
export function extractApiError(error, fallbackMessage = 'Something went wrong. Please try again.') {
  if (!error) {
    return { code: 'UNKNOWN_ERROR', message: fallbackMessage, status: null, fieldErrors: null };
  }

  const response = error.response;
  if (response?.data) {
    const apiError = response.data.error;
    if (apiError) {
      return {
        code: apiError.code || 'API_ERROR',
        message: apiError.message || fallbackMessage,
        status: response.status ?? null,
        fieldErrors: apiError.fieldErrors || null,
      };
    }
    if (typeof response.data.message === 'string') {
      return {
        code: 'API_ERROR',
        message: response.data.message,
        status: response.status ?? null,
        fieldErrors: null,
      };
    }
  }

  if (error.request && !response) {
    return {
      code: 'NETWORK_ERROR',
      message: 'Unable to reach the server. Please check your connection.',
      status: null,
      fieldErrors: null,
    };
  }

  return {
    code: error.code || 'CLIENT_ERROR',
    message: error.message || fallbackMessage,
    status: response?.status ?? null,
    fieldErrors: null,
  };
}
