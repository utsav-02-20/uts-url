export default function ErrorFallback({ error, onRetry, onDismiss }) {
  if (!error) {
    return null;
  }

  const code = error.code || 'API_ERROR';
  const status = error.status;

  let title = 'Unable to shorten URL';
  let hint = null;

  if (code === 'NETWORK_ERROR') {
    title = 'Connection error';
    hint = 'Check your internet connection and verify the server is running.';
  } else if (code === 'DUPLICATE_RESOURCE' || status === 409) {
    title = 'Custom alias unavailable';
    hint = 'Try a different custom alias or leave it blank to generate one automatically.';
  } else if (code === 'VALIDATION_ERROR' || status === 400) {
    title = 'Invalid URL request';
    hint = 'Verify the destination URL uses HTTP/HTTPS and check any custom alias or expiration date.';
  } else if (status >= 500) {
    title = 'Server error';
    hint = 'Something went wrong on our side. Please try again shortly.';
  }

  return (
    <div
      role="alert"
      className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-4 text-rose-900 shadow-xs"
    >
      <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
        <div className="space-y-1">
          <h3 className="text-sm font-semibold">{title}</h3>
          <p className="text-sm text-rose-800">{error.message || 'An unexpected error occurred.'}</p>
          {hint && <p className="text-xs text-rose-700">{hint}</p>}
        </div>
        <div className="flex shrink-0 items-center gap-2">
          {onRetry && (
            <button
              type="button"
              onClick={onRetry}
              className="rounded-lg border border-rose-300 bg-white px-3 py-1.5 text-xs font-medium text-rose-700 transition hover:bg-rose-100"
            >
              Retry
            </button>
          )}
          {onDismiss && (
            <button
              type="button"
              onClick={onDismiss}
              className="rounded-lg px-2.5 py-1.5 text-xs font-medium text-rose-700 transition hover:bg-rose-100"
            >
              Dismiss
            </button>
          )}
        </div>
      </div>
    </div>
  );
}
