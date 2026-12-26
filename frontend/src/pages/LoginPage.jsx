import { useEffect } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import LoginForm from '../components/LoginForm';
import { useAuth } from '../hooks/useAuth';

export default function LoginPage() {
  const { isAuthenticated, sessionExpired, clearSessionExpiredNotice } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const redirectTo = location.state?.from?.pathname || '/dashboard';

  useEffect(() => {
    return () => {
      if (sessionExpired) {
        clearSessionExpiredNotice();
      }
    };
  }, [sessionExpired, clearSessionExpiredNotice]);

  if (isAuthenticated) {
    return <Navigate to={redirectTo} replace />;
  }

  return (
    <section className="mx-auto max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-xs">
      <div className="mb-6">
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">Sign in</h1>
        <p className="mt-1.5 text-sm text-slate-600">
          Access your shortened links and management dashboard.
        </p>
      </div>

      {sessionExpired && (
        <div
          role="alert"
          className="mb-5 rounded-lg border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900"
        >
          Your session has expired. Please sign in again to continue.
        </div>
      )}

      <LoginForm onSuccess={() => navigate(redirectTo, { replace: true })} />

      <p className="mt-6 text-center text-sm text-slate-600">
        Need an account?{' '}
        <Link to="/register" className="font-semibold text-indigo-600 hover:text-indigo-700">
          Create one
        </Link>
      </p>
    </section>
  );
}
