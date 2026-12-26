import { useEffect, useState } from 'react';
import { toDateTimeLocalInput } from '../utils/dateUtils';
import { toIsoExpiration } from '../utils/urlValidation';
import ErrorAlert from './ErrorAlert';
import LoadingSpinner from './LoadingSpinner';

export default function EditUrlModal({ link, isSaving, error, onClose, onSave }) {
  const [active, setActive] = useState(true);
  const [expiresAt, setExpiresAt] = useState('');
  const [clearExpiration, setClearExpiration] = useState(false);
  const [validationError, setValidationError] = useState(null);

  useEffect(() => {
    if (!link) {
      return;
    }
    setActive(Boolean(link.active));
    setExpiresAt(toDateTimeLocalInput(link.expiresAt));
    setClearExpiration(false);
    setValidationError(null);
  }, [link]);

  useEffect(() => {
    if (!link) {
      return undefined;
    }
    const handleKeyDown = (event) => {
      if (event.key === 'Escape' && !isSaving) {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [link, isSaving, onClose]);

  if (!link) {
    return null;
  }

  const handleSubmit = (event) => {
    event.preventDefault();
    setValidationError(null);

    const payload = {};
    if (active !== Boolean(link.active)) {
      payload.active = active;
    }

    const originalLocal = toDateTimeLocalInput(link.expiresAt);
    if (clearExpiration) {
      if (link.expiresAt) {
        payload.clearExpiration = true;
      }
    } else if (expiresAt && expiresAt !== originalLocal) {
      const parsed = new Date(expiresAt);
      if (Number.isNaN(parsed.getTime()) || parsed.getTime() <= Date.now()) {
        setValidationError('Expiration date must be in the future.');
        return;
      }
      payload.expiresAt = toIsoExpiration(expiresAt);
    }

    if (Object.keys(payload).length === 0) {
      setValidationError('Make at least one change before saving.');
      return;
    }

    onSave(link.id, payload);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-[1px]"
      role="presentation"
      onClick={(event) => {
        if (event.target === event.currentTarget && !isSaving) {
          onClose();
        }
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="edit-url-modal-title"
        className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl"
      >
        <h2 id="edit-url-modal-title" className="text-lg font-bold text-slate-900">
          Edit short link
        </h2>
        <p className="mt-1 text-sm text-slate-600">
          Short code: <span className="font-mono font-semibold text-slate-900">/{link.shortCode}</span>
        </p>

        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          {(validationError || error) && (
            <ErrorAlert title="Unable to update link" message={validationError || error} />
          )}

          <label className="flex cursor-pointer items-start gap-3 rounded-lg border border-slate-200 p-3 hover:bg-slate-50">
            <input
              type="checkbox"
              checked={active}
              onChange={(event) => setActive(event.target.checked)}
              className="mt-0.5 h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
            />
            <span className="text-sm">
              <span className="block font-medium text-slate-900">Link is active</span>
              <span className="block text-xs text-slate-500">
                Inactive links return HTTP 410 Gone until re-enabled.
              </span>
            </span>
          </label>

          <div>
            <label htmlFor="edit-expires-at" className="block text-sm font-medium text-slate-700">
              Expiration date
            </label>
            <input
              id="edit-expires-at"
              type="datetime-local"
              disabled={clearExpiration}
              value={clearExpiration ? '' : expiresAt}
              onChange={(event) => {
                setExpiresAt(event.target.value);
                setValidationError(null);
              }}
              className="mt-1.5 block w-full rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm text-slate-900 shadow-xs focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 disabled:bg-slate-100 disabled:text-slate-400"
            />
          </div>

          {link.expiresAt && (
            <label className="flex cursor-pointer items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                checked={clearExpiration}
                onChange={(event) => {
                  setClearExpiration(event.target.checked);
                  setValidationError(null);
                }}
                className="h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
              />
              <span>Remove expiration (never expire)</span>
            </label>
          )}

          <div className="flex items-center justify-end gap-3 pt-2">
            <button
              type="button"
              disabled={isSaving}
              onClick={onClose}
              className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:opacity-60"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={isSaving}
              className="inline-flex items-center gap-2 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-xs transition hover:bg-indigo-700 disabled:opacity-60"
            >
              {isSaving && <LoadingSpinner size="sm" decorative />}
              <span>{isSaving ? 'Saving...' : 'Save changes'}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
