import { useRef, useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { urlService } from '../services/urlService';
import { extractApiError } from '../utils/errorUtils';
import { toIsoExpiration, validateShortenForm } from '../utils/urlValidation';
import ErrorFallback from './ErrorFallback';
import LoadingSpinner from './LoadingSpinner';

const INITIAL_VALUES = {
  originalUrl: '',
  customAlias: '',
  expiresAt: '',
};

function createIdempotencyKey() {
  if (typeof globalThis.crypto?.randomUUID === 'function') {
    return globalThis.crypto.randomUUID();
  }
  return `uts-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
}

export default function ShortenForm({ onCreated }) {
  const [formValues, setFormValues] = useState(INITIAL_VALUES);
  const [fieldErrors, setFieldErrors] = useState({});
  const [apiError, setApiError] = useState(null);
  const idempotencyKeyRef = useRef(createIdempotencyKey());

  const mutation = useMutation({
    mutationFn: ({ payload, idempotencyKey }) => urlService.createUrl(payload, idempotencyKey),
    onSuccess: (result) => {
      setApiError(null);
      setFieldErrors({});
      setFormValues(INITIAL_VALUES);
      idempotencyKeyRef.current = createIdempotencyKey();
      onCreated?.(result.data, result.replayed);
    },
    onError: (error) => {
      const normalized = error.normalized || extractApiError(error);
      if (normalized.fieldErrors) {
        setFieldErrors((prev) => ({ ...prev, ...normalized.fieldErrors }));
      }
      setApiError(normalized);
    },
  });

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFormValues((prev) => ({ ...prev, [name]: value }));
    idempotencyKeyRef.current = createIdempotencyKey();
    if (fieldErrors[name]) {
      setFieldErrors((prev) => ({ ...prev, [name]: undefined }));
    }
    if (apiError) {
      setApiError(null);
    }
  };

  const submitPayload = () => {
    const errors = validateShortenForm(formValues);
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    const payload = {
      originalUrl: formValues.originalUrl.trim(),
      customAlias: formValues.customAlias.trim() || null,
      expiresAt: toIsoExpiration(formValues.expiresAt),
    };

    mutation.mutate({ payload, idempotencyKey: idempotencyKeyRef.current });
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    submitPayload();
  };

  const inputClass = (fieldName) =>
    `mt-1.5 block w-full rounded-lg border px-3.5 py-2.5 text-sm text-slate-900 shadow-xs transition focus:outline-none focus:ring-2 focus:ring-indigo-500 ${
      fieldErrors[fieldName] ? 'border-rose-400 bg-rose-50/40' : 'border-slate-300 bg-white'
    }`;

  return (
    <form
      onSubmit={handleSubmit}
      noValidate
      className="space-y-5 rounded-2xl border border-slate-200 bg-white p-6 shadow-xs sm:p-8"
    >
      <div>
        <h2 className="text-lg font-semibold text-slate-900">Shorten a link</h2>
        <p className="mt-1 text-sm text-slate-600">
          Paste a long HTTP or HTTPS URL, optionally set a custom alias or expiration date.
        </p>
      </div>

      {apiError && (
        <ErrorFallback
          error={apiError}
          onRetry={apiError.code === 'NETWORK_ERROR' ? submitPayload : undefined}
          onDismiss={() => setApiError(null)}
        />
      )}

      <div>
        <label htmlFor="shorten-original-url" className="block text-sm font-medium text-slate-700">
          Long URL
        </label>
        <input
          id="shorten-original-url"
          name="originalUrl"
          type="url"
          value={formValues.originalUrl}
          onChange={handleChange}
          aria-invalid={Boolean(fieldErrors.originalUrl)}
          aria-describedby={fieldErrors.originalUrl ? 'shorten-original-url-error' : undefined}
          placeholder="https://example.com/very/long/path?utm_source=app"
          className={inputClass('originalUrl')}
        />
        {fieldErrors.originalUrl && (
          <p id="shorten-original-url-error" className="mt-1.5 text-xs font-medium text-rose-600">
            {fieldErrors.originalUrl}
          </p>
        )}
      </div>

      <div className="grid gap-4 sm:grid-cols-2">
        <div>
          <label htmlFor="shorten-custom-alias" className="block text-sm font-medium text-slate-700">
            Custom alias <span className="font-normal text-slate-400">(optional)</span>
          </label>
          <input
            id="shorten-custom-alias"
            name="customAlias"
            type="text"
            value={formValues.customAlias}
            onChange={handleChange}
            aria-invalid={Boolean(fieldErrors.customAlias)}
            aria-describedby={fieldErrors.customAlias ? 'shorten-custom-alias-error' : undefined}
            placeholder="my-launch-link"
            className={inputClass('customAlias')}
          />
          {fieldErrors.customAlias && (
            <p id="shorten-custom-alias-error" className="mt-1.5 text-xs font-medium text-rose-600">
              {fieldErrors.customAlias}
            </p>
          )}
        </div>

        <div>
          <label htmlFor="shorten-expires-at" className="block text-sm font-medium text-slate-700">
            Expiration date <span className="font-normal text-slate-400">(optional)</span>
          </label>
          <input
            id="shorten-expires-at"
            name="expiresAt"
            type="datetime-local"
            value={formValues.expiresAt}
            onChange={handleChange}
            aria-invalid={Boolean(fieldErrors.expiresAt)}
            aria-describedby={fieldErrors.expiresAt ? 'shorten-expires-at-error' : undefined}
            className={inputClass('expiresAt')}
          />
          {fieldErrors.expiresAt && (
            <p id="shorten-expires-at-error" className="mt-1.5 text-xs font-medium text-rose-600">
              {fieldErrors.expiresAt}
            </p>
          )}
        </div>
      </div>

      <button
        type="submit"
        disabled={mutation.isPending}
        className="flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white shadow-xs transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60 sm:w-auto"
      >
        {mutation.isPending && <LoadingSpinner size="sm" decorative />}
        <span>{mutation.isPending ? 'Shortening...' : 'Shorten URL'}</span>
      </button>
    </form>
  );
}
