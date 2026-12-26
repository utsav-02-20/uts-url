import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import AppRoutes from '../routes/AppRoutes';

vi.mock('../services/urlService', () => ({
  urlService: {
    createUrl: vi.fn(),
    listUrls: vi.fn().mockResolvedValue({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
      first: true,
      last: true,
    }),
    getUrlDetails: vi.fn(),
    updateUrl: vi.fn(),
    deleteUrl: vi.fn(),
  },
}));

function renderRoute(initialEntry = '/', initialUser = null) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider initialUser={initialUser}>
        <MemoryRouter initialEntries={[initialEntry]}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

describe('AppRoutes and MainLayout', () => {
  it('renders HomePage and guest navigation links', () => {
    renderRoute('/');
    expect(screen.getByRole('heading', { name: /shorten, share, and manage/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Sign in' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Get started' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Dashboard' })).not.toBeInTheDocument();
  });

  it('redirects unauthenticated visitors from Dashboard to Login', () => {
    renderRoute('/dashboard');
    expect(screen.getByRole('heading', { name: /sign in/i })).toBeInTheDocument();
  });

  it('renders Login, Register, authenticated Dashboard, and NotFound routes', () => {
    const login = renderRoute('/login');
    expect(screen.getByRole('heading', { name: /sign in/i })).toBeInTheDocument();
    login.unmount();

    const register = renderRoute('/register');
    expect(screen.getByRole('heading', { name: /create account/i })).toBeInTheDocument();
    register.unmount();

    const dashboard = renderRoute('/dashboard', { id: 1, email: 'alice@example.com', fullName: 'Alice' });
    expect(screen.getByRole('heading', { name: /links dashboard/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Dashboard' })).toBeInTheDocument();
    dashboard.unmount();

    renderRoute('/non-existent-route');
    expect(screen.getByRole('heading', { name: /page not found/i })).toBeInTheDocument();
  });

  it('toggles mobile navigation menu cleanly', async () => {
    const user = userEvent.setup();
    renderRoute('/');

    const toggle = screen.getByRole('button', { name: /toggle navigation menu/i });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');

    await user.click(toggle);
    expect(toggle).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByRole('navigation', { name: /mobile navigation/i })).toBeInTheDocument();

    await user.click(toggle);
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
  });
});
