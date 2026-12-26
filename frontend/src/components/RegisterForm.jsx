import { useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import { extractApiError } from '../utils/errorUtils';
import ErrorAlert from './ErrorAlert';
import LoadingSpinner from './LoadingSpinner';

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function validateRegistration({ fullName, email, password, confirmPassword }) {
  const errors = {};
  const trimmedName = fullName.trim();
  const trimmedEmail = email.trim();

  if (!trimmedName) {
    errors.fullName = 'Full name is required';
  } else if (trimmedName.length < 2 || trimmedName.length > 100) {
    errors.fullName = 'Full name must be between 2 and 100 characters';
  }

  if (!trimmedEmail) {
    errors.email = 'Email is required';
  } else if (trimmedEmail.length > 255 || !EMAIL_PATTERN.test(trimmedEmail)) {
    errors.email = 'Enter a valid email address';
  }

  if (!password) {
    errors.password = 'Password is required';
  } else if (password.length < 8 || password.length > 72) {
    errors.password = 'Password must be between 8 and 72 characters';
  }

  if (!confirmPassword) {
    errors.confirmPassword = 'Please confirm your password';
  } else if (confirmPassword !== password) {
    errors.confirmPassword = 'Passwords do not match';
  }

  return errors;
}

export default function RegisterForm({ onSuccess }) {
  const { register } = useAuth();
  const [formValues, setFormValues] = useState({
    fullName: '',
    email: '',
    password: '',
    confirmPassword: '',
  });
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
    const errors = validateRegistration(formValues);
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setIsSubmitting(true);
    setSubmitError(null);
    try {
      const data = await register({
        fullName: formValues.fullName,
        email: formValues.email,
        password: formValues.password,
      });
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

  const inputClass = (fieldName) =>
    `mt-1.5 block w-full rounded-lg border px-3.5 py-2.5 text-sm text-slate-900 shadow-xs transition focus:outline-none focus:ring-2 focus:ring-indigo-500 ${
      fieldErrors[fieldName] ? 'border-rose-400 bg-rose-50/40' : 'border-slate-300 bg-white'
    }`;

  return (
    <form onSubmit={handleSubmit} noValidate className="space-y-4">
      {submitError && <ErrorAlert title="Registration failed" message={submitError} />}

      <div>
        <label htmlFor="register-full-name" className="block text-sm font-medium text-slate-700">
          Full name
        </label>
        <input
          id="register-full-name"
          name="fullName"
          type="text"
          autoComplete="name"
          value={formValues.fullName}
          onChange={handleChange}
          aria-invalid={Boolean(fieldErrors.fullName)}
          aria-describedby={fieldErrors.fullName ? 'register-full-name-error' : undefined}
          className={inputClass('fullName')}
          placeholder="Jane Doe"
        />
        {fieldErrors.fullName && (
          <p id="register-full-name-error" className="mt-1.5 text-xs font-medium text-rose-600">
            {fieldErrors.fullName}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="register-email" className="block text-sm font-medium text-slate-700">
          Email address
        </label>
        <input
          id="register-email"
          name="email"
          type="email"
          autoComplete="email"
          value={formValues.email}
          onChange={handleChange}
          aria-invalid={Boolean(fieldErrors.email)}
          aria-describedby={fieldErrors.email ? 'register-email-error' : undefined}
          className={inputClass('email')}
          placeholder="you@example.com"
        />
        {fieldErrors.email && (
          <p id="register-email-error" className="mt-1.5 text-xs font-medium text-rose-600">
            {fieldErrors.email}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="register-password" className="block text-sm font-medium text-slate-700">
          Password
        </label>
        <input
          id="register-password"
          name="password"
          type="password"
          autoComplete="new-password"
          value={formValues.password}
          onChange={handleChange}
          aria-invalid={Boolean(fieldErrors.password)}
          aria-describedby={fieldErrors.password ? 'register-password-error' : undefined}
          className={inputClass('password')}
          placeholder="At least 8 characters"
        />
        {fieldErrors.password && (
          <p id="register-password-error" className="mt-1.5 text-xs font-medium text-rose-600">
            {fieldErrors.password}
          </p>
        )}
      </div>

      <div>
        <label htmlFor="register-confirm-password" className="block text-sm font-medium text-slate-700">
          Confirm password
        </label>
        <input
          id="register-confirm-password"
          name="confirmPassword"
          type="password"
          autoComplete="new-password"
          value={formValues.confirmPassword}
          onChange={handleChange}
          aria-invalid={Boolean(fieldErrors.confirmPassword)}
          aria-describedby={fieldErrors.confirmPassword ? 'register-confirm-password-error' : undefined}
          className={inputClass('confirmPassword')}
          placeholder="Repeat your password"
        />
        {fieldErrors.confirmPassword && (
          <p id="register-confirm-password-error" className="mt-1.5 text-xs font-medium text-rose-600">
            {fieldErrors.confirmPassword}
          </p>
        )}
      </div>

      <button
        type="submit"
        disabled={isSubmitting}
        className="mt-2 flex w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white shadow-xs transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-60"
      >
        {isSubmitting && <LoadingSpinner size="sm" decorative />}
        <span>{isSubmitting ? 'Creating account...' : 'Create account'}</span>
      </button>
    </form>
  );
}
