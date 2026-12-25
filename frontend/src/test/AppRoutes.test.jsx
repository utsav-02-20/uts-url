import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import AppRoutes from '../routes/AppRoutes';

function renderRoute(initialEntry = '/') {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter initialEntries={[initialEntry]}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

describe('AppRoutes and MainLayout', () => {
  it('renders HomePage and navigation links', () => {
    renderRoute('/');
    expect(screen.getByRole('heading', { name: /shorten, share, and manage/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Dashboard' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Sign in' })).toBeInTheDocument();
  });

  it('renders Login, Register, Dashboard, and NotFound routes', () => {
    const { unmount } = renderRoute('/login');
    expect(screen.getByRole('heading', { name: /sign in/i })).toBeInTheDocument();
    unmount();

    const register = renderRoute('/register');
    expect(screen.getByRole('heading', { name: /create account/i })).toBeInTheDocument();
    register.unmount();

    const dashboard = renderRoute('/dashboard');
    expect(screen.getByRole('heading', { name: /links dashboard/i })).toBeInTheDocument();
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
