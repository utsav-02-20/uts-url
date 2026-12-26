import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import AppRoutes from '../routes/AppRoutes';
import { authService } from '../services/authService';
import { getAccessToken, getRefreshToken } from '../utils/tokenStorage';

vi.mock('../services/authService', () => ({
  authService: {
    login: vi.fn(),
    register: vi.fn(),
    refresh: vi.fn(),
    logout: vi.fn(),
    getCurrentUser: vi.fn(),
  },
}));

function renderApp(initialEntry = '/login', initialUser = null) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const clearCacheSpy = vi.spyOn(queryClient, 'clear');

  const utils = render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider initialUser={initialUser} onClearCache={() => queryClient.clear()}>
        <MemoryRouter initialEntries={[initialEntry]}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );

  return { ...utils, clearCacheSpy };
}

beforeEach(() => {
  vi.clearAllMocks();
});

describe('Auth forms and flows', () => {
  it('validates login inputs before calling the API', async () => {
    const user = userEvent.setup();
    renderApp('/login');

    await user.click(screen.getByRole('button', { name: 'Sign in' }));
    expect(screen.getByText('Email is required')).toBeInTheDocument();
    expect(screen.getByText('Password is required')).toBeInTheDocument();
    expect(authService.login).not.toHaveBeenCalled();

    await user.type(screen.getByLabelText(/email address/i), 'not-an-email');
    await user.type(screen.getByLabelText(/password/i), 'Secret123!');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));
    expect(screen.getByText('Enter a valid email address')).toBeInTheDocument();
    expect(authService.login).not.toHaveBeenCalled();
  });

  it('logs in user, keeps tokens in memory only, and redirects to dashboard', async () => {
    const user = userEvent.setup();
    authService.login.mockResolvedValue({
      accessToken: 'jwt-access-1',
      refreshToken: 'opaque-refresh-1',
      user: { id: 10, email: 'alice@example.com', fullName: 'Alice Doe' },
    });

    renderApp('/login');

    await user.type(screen.getByLabelText(/email address/i), '  alice@example.com  ');
    await user.type(screen.getByLabelText(/password/i), 'StrongPass123!');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /links dashboard/i })).toBeInTheDocument();
    });

    expect(authService.login).toHaveBeenCalledWith({
      email: 'alice@example.com',
      password: 'StrongPass123!',
    });
    expect(getAccessToken()).toBe('jwt-access-1');
    expect(getRefreshToken()).toBe('opaque-refresh-1');
    expect(screen.getByText('Alice Doe')).toBeInTheDocument();
  });

  it('displays backend error message when login fails', async () => {
    const user = userEvent.setup();
    authService.login.mockRejectedValue({
      normalized: { code: 'UNAUTHORIZED', message: 'Invalid email or password' },
    });

    renderApp('/login');
    await user.type(screen.getByLabelText(/email address/i), 'alice@example.com');
    await user.type(screen.getByLabelText(/password/i), 'WrongPass123!');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
  });

  it('validates registration fields and registers a new user', async () => {
    const user = userEvent.setup();
    authService.register.mockResolvedValue({
      accessToken: 'jwt-reg',
      refreshToken: 'refresh-reg',
      user: { id: 20, email: 'bob@example.com', fullName: 'Bob Smith' },
    });

    renderApp('/register');

    await user.type(screen.getByLabelText(/full name/i), 'Bob Smith');
    await user.type(screen.getByLabelText(/email address/i), 'bob@example.com');
    await user.type(screen.getByLabelText(/^password$/i), 'StrongPass123!');
    await user.type(screen.getByLabelText(/confirm password/i), 'DifferentPass!');
    await user.click(screen.getByRole('button', { name: 'Create account' }));

    expect(screen.getByText('Passwords do not match')).toBeInTheDocument();
    expect(authService.register).not.toHaveBeenCalled();

    await user.clear(screen.getByLabelText(/confirm password/i));
    await user.type(screen.getByLabelText(/confirm password/i), 'StrongPass123!');
    await user.click(screen.getByRole('button', { name: 'Create account' }));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /links dashboard/i })).toBeInTheDocument();
    });

    expect(authService.register).toHaveBeenCalledWith({
      fullName: 'Bob Smith',
      email: 'bob@example.com',
      password: 'StrongPass123!',
    });
  });

  it('revokes refresh token, clears query cache, and redirects to login on sign out', async () => {
    const user = userEvent.setup();
    authService.login.mockResolvedValue({
      accessToken: 'jwt-1',
      refreshToken: 'refresh-1',
      user: { id: 1, email: 'alice@example.com', fullName: 'Alice' },
    });
    authService.logout.mockResolvedValue();

    const { clearCacheSpy } = renderApp('/login');

    await user.type(screen.getByLabelText(/email address/i), 'alice@example.com');
    await user.type(screen.getByLabelText(/password/i), 'StrongPass123!');
    await user.click(screen.getByRole('button', { name: 'Sign in' }));

    await screen.findByRole('heading', { name: /links dashboard/i });

    await user.click(screen.getByRole('button', { name: 'Sign out' }));

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /sign in/i })).toBeInTheDocument();
    });

    expect(authService.logout).toHaveBeenCalledWith('refresh-1');
    expect(getAccessToken()).toBeNull();
    expect(getRefreshToken()).toBeNull();
    expect(clearCacheSpy).toHaveBeenCalled();
  });
});
