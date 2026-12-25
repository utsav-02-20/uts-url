import { Link } from 'react-router-dom';

export default function HomePage() {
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
