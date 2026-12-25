import { act, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import ProtectedRoute from '../components/ProtectedRoute';
import { AuthProvider } from '../context/AuthContext';
import LoginPage from '../pages/LoginPage';
import { notifyUnauthorized } from '../utils/tokenStorage';

describe('ProtectedRoute and expired session handling', () => {
  it('redirects unauthenticated users to login and displays expired-session alert after timeout', () => {
    render(
      <AuthProvider initialUser={{ id: 1, email: 'alice@example.com' }}>
        <MemoryRouter initialEntries={['/dashboard']}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route
              path="/dashboard"
              element={
                <ProtectedRoute>
                  <h1>Secret Dashboard</h1>
                </ProtectedRoute>
              }
            />
          </Routes>
        </MemoryRouter>
      </AuthProvider>,
    );

    expect(screen.getByRole('heading', { name: 'Secret Dashboard' })).toBeInTheDocument();

    act(() => {
      notifyUnauthorized({ reason: 'expired' });
    });

    expect(screen.getByRole('heading', { name: /sign in/i })).toBeInTheDocument();
    expect(screen.getByRole('alert')).toHaveTextContent(/session has expired/i);
  });
});
