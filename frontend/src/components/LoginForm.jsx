import { useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import { extractApiError } from '../utils/errorUtils';
import ErrorAlert from './ErrorAlert';
import LoadingSpinner from './LoadingSpinner';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function validateLogin({ email, password }) {
  const errors = {};
  const trimmedEmail = email.trim();

  if (!trimmedEmail) {
    errors.email = 'Email is required';
  } else if (!EMAIL_PATTERN.test(trimmedEmail)) {
    errors.email = 'Enter a valid email address';
  }

  if (!password) {
    errors.password = 'Password is required';
  }

  return errors;
}

export default function LoginForm({ onSuccess }) {
  const { login } = useAuth();
  const [formValues, setFormValues] = useState({ email: '', password: '' });
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFormValues((prev) => ({ ...prev, [name]: value }));
    if (fieldErrors[name]) {
      setFieldErrors((prev) => ({ ...prev, [name]: undefined }));
    }
    if (submitError) {
      setSubmitError(null);
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const errors = validateLogin(formValues);
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setIsSubmitting(true);
    setSubmitError(null);
    try {
      const data = await login(formValues);
      onSuccess?.(data);
    } catch (error) {
      const normalized = error.normalized || extractApiError(error);
      if (normalized.fieldErrors) {
        setFieldErrors((prev) => ({ ...prev, ...normalized.fieldErrors }));
      }
      setSubmitError(normalized.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} noValidate className="space-y-5">
      {submitError && <ErrorAlert title="Sign in failed" message={submitError} />}

      <div>
        <label htmlFor="login-email" className="block text-sm font-medium text-slate-700">
          Email address
        </label>
        <input
          id="login-email"
          name="email"
          type="email"
          autoComplete="email"
          value={formValues.email}
          onChange={handleChange}
          aria-invalid={Boolean(fieldErrors.email)}
          aria-describedby={fieldErrors.email ? 'login-email-error' : undefined}
          className={`mt-1.5 block w-full rounded-lg border px-3.5 py-2.5 text-sm text-slate-900 shadow-xs transition focus:outline-none focus:ring-2 focus:ring-indigo-500 ${
            fieldErrors.email ? 'border-rose-400 bg-rose-50/40' : 'border-slate-300 bg-white'
          }`}
          placeholder="you@example.com"
        />
        {fieldErrors.email && (
          <p id="login-email-error" className="mt-1.5 text-xs font-medium text-rose-600">
            {fieldErrors.email}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="login-password" className="block text-sm font-medium text-slate-700">
          Password
        </label>
        <input
          id="login-password"
          name="password"
          type="password"
          autoComplete="current-password"
          value={formValues.password}
          onChange={handleChange}
          aria-invalid={Boolean(fieldErrors.password)}
          aria-describedby={fieldErrors.password ? 'login-password-error' : undefined}
          className={`mt-1.5 block w-full rounded-lg border px-3.5 py-2.5 text-sm text-slate-900 shadow-xs transition focus:outline-none focus:ring-2 focus:ring-indigo-500 ${
            fieldErrors.password ? 'border-rose-400 bg-rose-50/40' : 'border-slate-300 bg-white'
          }`}
          placeholder="Enter your password"
        />
        {fieldErrors.password && (
          <p id="login-password-error" className="mt-1.5 text-xs font-medium text-rose-600">
            {fieldErrors.password}
          </p>
        )}
      </div>

      <button
        type="submit"
        disabled={isSubmitting}
        className="flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-xs transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {isSubmitting && <LoadingSpinner size="sm" decorative />}
        <span>{isSubmitting ? 'Signing in...' : 'Sign in'}</span>
      </button>
    </form>
  );
}
