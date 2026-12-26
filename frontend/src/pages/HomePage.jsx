import { useState } from 'react';
import { Link } from 'react-router-dom';
import ResultCard from '../components/ResultCard';
import ShortenForm from '../components/ShortenForm';
import { useAuth } from '../hooks/useAuth';

export default function HomePage() {
  const { isAuthenticated } = useAuth();
  const [latestResult, setLatestResult] = useState(null);

  if (isAuthenticated) {
    return (
      <section className="mx-auto max-w-3xl space-y-6">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h1 className="text-3xl font-bold tracking-tight text-slate-900">
              Create a short link
            </h1>
            <p className="mt-1 text-sm text-slate-600">
              Generate clean, trackable short URLs with optional aliases and expiration dates.
            </p>
          </div>
          <Link
            to="/dashboard"
            className="text-sm font-semibold text-indigo-600 hover:text-indigo-700"
          >
            View all links →
          </Link>
        </div>

        <ShortenForm onCreated={(data) => setLatestResult(data)} />
        <ResultCard result={latestResult} />
      </section>
    );
  }

  return (
    <section className="mx-auto max-w-3xl text-center">
      <span className="inline-flex items-center rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-semibold text-indigo-700">
        Fast, secure link management
      </span>
      <h1 className="mt-6 text-4xl font-bold tracking-tight text-slate-900 sm:text-5xl">
        Shorten, share, and manage every link with confidence
      </h1>
      <p className="mt-4 text-lg text-slate-600">
        Built with Spring Boot, MySQL, and React. Create custom aliases, control expiration,
        and keep full ownership of your URLs.
      </p>
      <div className="mt-8 flex flex-col items-center justify-center gap-3 sm:flex-row">
        <Link
          to="/register"
          className="w-full rounded-xl bg-indigo-600 px-6 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-indigo-700 sm:w-auto"
        >
          Create account
        </Link>
        <Link
          to="/dashboard"
          className="w-full rounded-xl border border-slate-300 bg-white px-6 py-3 text-sm font-semibold text-slate-700 transition hover:bg-slate-100 sm:w-auto"
        >
          Open dashboard
        </Link>
      </div>
    </section>
  );
}
