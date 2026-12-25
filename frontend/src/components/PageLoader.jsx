import LoadingSpinner from './LoadingSpinner';

export default function PageLoader({ message = 'Loading content...' }) {
  return (
    <div
      role="status"
      aria-live="polite"
      className="flex min-h-[40vh] flex-col items-center justify-center gap-3 py-12"
    >
      <LoadingSpinner size="lg" decorative />
      <p className="text-sm font-medium text-slate-600">{message}</p>
    </div>
  );
}
