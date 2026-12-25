import { Link } from 'react-router-dom';

export default function RegisterPage() {
  return (
    <section className="mx-auto max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-xs">
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">Create account</h1>
      <p className="mt-2 text-sm text-slate-600">
        User registration and session management will be completed in Phase 8.
      </p>
      <p className="mt-6 text-sm text-slate-600">
        Already have an account?{' '}
        <Link to="/login" className="font-semibold text-indigo-600 hover:text-indigo-700">
          Sign in
        </Link>
      </p>
    </section>
  );
}
