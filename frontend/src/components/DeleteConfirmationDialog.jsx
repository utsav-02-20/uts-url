import { useEffect } from 'react';
import ErrorAlert from './ErrorAlert';
import LoadingSpinner from './LoadingSpinner';

export default function DeleteConfirmationDialog({
  link,
  isDeleting,
  error,
  onCancel,
  onConfirm,
}) {
  useEffect(() => {
    if (!link) {
      return undefined;
    }
    const handleKeyDown = (event) => {
      if (event.key === 'Escape' && !isDeleting) {
        onCancel();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [link, isDeleting, onCancel]);

  if (!link) {
    return null;
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-[1px]"
      role="presentation"
      onClick={(event) => {
        if (event.target === event.currentTarget && !isDeleting) {
          onCancel();
        }
      }}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="delete-dialog-title"
        className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl"
      >
        <h2 id="delete-dialog-title" className="text-lg font-bold text-slate-900">
          Delete short link?
        </h2>
        <p className="mt-2 text-sm text-slate-600">
          Are you sure you want to delete{' '}
          <span className="font-mono font-semibold text-slate-900">/{link.shortCode}</span>? It
          will immediately stop redirecting. The record is soft-deleted to preserve history, and
          this short code cannot be reused.
        </p>

        {error && (
          <div className="mt-4">
            <ErrorAlert title="Delete failed" message={error} />
          </div>
        )}

        <div className="mt-6 flex items-center justify-end gap-3">
          <button
            type="button"
            disabled={isDeleting}
            onClick={onCancel}
            className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:opacity-60"
          >
            Cancel
          </button>
          <button
            type="button"
            disabled={isDeleting}
            onClick={() => onConfirm(link.id)}
            className="inline-flex items-center gap-2 rounded-lg bg-rose-600 px-4 py-2 text-sm font-semibold text-white shadow-xs transition hover:bg-rose-700 disabled:opacity-60"
          >
            {isDeleting && <LoadingSpinner size="sm" decorative />}
            <span>{isDeleting ? 'Deleting...' : 'Delete link'}</span>
          </button>
        </div>
      </div>
    </div>
  );
}
