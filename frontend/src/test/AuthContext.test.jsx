import { act, render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import { useAuth } from '../hooks/useAuth';
import { getAccessToken, notifyUnauthorized } from '../utils/tokenStorage';

function AuthProbe() {
  const { user, isAuthenticated, establishSession, clearSession } = useAuth();

  return (
    <div>
      <p data-testid="status">{isAuthenticated ? `auth:${user.email}` : 'anon'}</p>
      <button
        type="button"
        onClick={() =>
          establishSession({
            accessToken: 'jwt-in-memory',
            user: { id: 1, email: 'alice@example.com', fullName: 'Alice' },
          })
        }
      >
        Login
      </button>
      <button type="button" onClick={clearSession}>
        Logout
      </button>
    </div>
  );
}

describe('AuthContext', () => {
  it('stores access token in memory only and reacts to unauthorized notifications', async () => {
    const user = userEvent.setup();
    render(
      <AuthProvider>
        <AuthProbe />
      </AuthProvider>,
    );

    expect(screen.getByTestId('status')).toHaveTextContent('anon');

    await user.click(screen.getByRole('button', { name: 'Login' }));
    expect(screen.getByTestId('status')).toHaveTextContent('auth:alice@example.com');
    expect(getAccessToken()).toBe('jwt-in-memory');
    expect(window.localStorage?.length ?? 0).toBe(0);
    expect(window.sessionStorage?.length ?? 0).toBe(0);

    act(() => {
      notifyUnauthorized();
    });
    expect(screen.getByTestId('status')).toHaveTextContent('anon');
  });

  it('clears session and in-memory token on logout', async () => {
    const user = userEvent.setup();
    render(
      <AuthProvider>
        <AuthProbe />
      </AuthProvider>,
    );

    await user.click(screen.getByRole('button', { name: 'Login' }));
    await user.click(screen.getByRole('button', { name: 'Logout' }));

    expect(screen.getByTestId('status')).toHaveTextContent('anon');
    expect(getAccessToken()).toBeNull();
  });

  it('throws when useAuth is used outside AuthProvider', () => {
    expect(() => render(<AuthProbe />)).toThrow(/useAuth must be used within an AuthProvider/i);
  });
});
