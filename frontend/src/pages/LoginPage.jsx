import { Link } from 'react-router-dom';

export default function LoginPage() {
  return (
    <section className="mx-auto max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-xs">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">Sign in</h1>
      <p className="mt-2 text-sm text-slate-600">
        Authentication forms will be connected to the Spring Boot API in Phase 8.
      </p>
      <p className="mt-6 text-sm text-slate-600">
        Need an account?{' '}
        <Link to="/register" className="font-semibold text-indigo-600 hover:text-indigo-700">
          Register
        </Link>
      </p>
    </section>
  );
}
