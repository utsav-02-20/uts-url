import { Link } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';

export default function ExpiredPage() {
  const { isAuthenticated } = useAuth();

  return (
    <section className="mx-auto max-w-lg rounded-2xl border border-amber-200 bg-white p-8 text-center shadow-xs sm:p-10">
      <span className="inline-flex h-12 w-12 items-center justify-center rounded-full bg-amber-100 text-amber-700">
        <svg
          className="h-6 w-6"
          fill="none"
          viewBox="0 0 24 24"
          strokeWidth="1.75"
          stroke="currentColor"
          aria-hidden="true"
        >
          <path
            strokeLinecap="round"
            strokeLinejoin="round"
            d="M12 6v6h4.5m4.5 0a9 9 0 11-18 0 9 9 0 0118 0z"
          />
        </svg>
      </span>
      <h1 className="mt-5 text-2xl font-bold tracking-tight text-slate-900">
        This short link has expired
      </h1>
      <p className="mt-2 text-sm text-slate-600">
        The link you tried to open is no longer active because it has expired or been deactivated
        by its owner.
      </p>
      <div className="mt-7 flex flex-col items-center justify-center gap-3 sm:flex-row">
        <Link
          to="/"
          className="w-full rounded-lg bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-indigo-700 sm:w-auto"
        >
          Back to home
        </Link>
        {isAuthenticated ? (
          <Link
            to="/dashboard"
            className="w-full rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 sm:w-auto"
          >
            Go to dashboard
          </Link>
        ) : (
          <Link
            to="/login"
            className="w-full rounded-lg border border-slate-300 bg-white px-5 py-2.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50 sm:w-auto"
          >
            Sign in
          </Link>
        )}
      </div>
    </section>
  );
}
