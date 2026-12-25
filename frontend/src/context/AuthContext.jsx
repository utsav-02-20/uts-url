import { createContext, useCallback, useEffect, useMemo, useState } from 'react';
import { authService } from '../services/authService';
import {
  clearTokens,
  getRefreshToken,
  onSessionRefreshed,
  onUnauthorized,
  setTokens,
} from '../utils/tokenStorage';

export const AuthContext = createContext(null);

export function AuthProvider({ children, initialUser = null, onClearCache }) {
  const [user, setUser] = useState(initialUser);
  const [isLoading, setIsLoading] = useState(false);
  const [sessionExpired, setSessionExpired] = useState(false);

  const clearSession = useCallback(
    ({ expired = false } = {}) => {
      clearTokens();
      setUser(null);
      setSessionExpired(expired);
      onClearCache?.();
    },
    [onClearCache],
  );

  const establishSession = useCallback(({ accessToken, refreshToken, user: nextUser }) => {
    setTokens({ accessToken, refreshToken });
    setUser(nextUser || null);
    setSessionExpired(false);
  }, []);

  const clearSessionExpiredNotice = useCallback(() => {
    setSessionExpired(false);
  }, []);

  const login = useCallback(
    async (credentials) => {
      setIsLoading(true);
      try {
        const data = await authService.login({
          email: credentials.email.trim(),
          password: credentials.password,
        });
        establishSession(data);
        return data;
      } finally {
        setIsLoading(false);
      }
    },
    [establishSession],
  );

  const register = useCallback(
    async (payload) => {
      setIsLoading(true);
      try {
        const data = await authService.register({
          fullName: payload.fullName.trim(),
          email: payload.email.trim(),
          password: payload.password,
        });
        establishSession(data);
        return data;
      } finally {
        setIsLoading(false);
      }
    },
    [establishSession],
  );

  const refreshSession = useCallback(async () => {
    const currentRefreshToken = getRefreshToken();
    if (!currentRefreshToken) {
      clearSession({ expired: true });
      return null;
    }

    try {
      const data = await authService.refresh(currentRefreshToken);
      establishSession(data);
      return data;
    } catch {
      clearSession({ expired: true });
      return null;
    }
  }, [clearSession, establishSession]);

  const logout = useCallback(async () => {
    const currentRefreshToken = getRefreshToken();
    setIsLoading(true);
    try {
      if (currentRefreshToken) {
        await authService.logout(currentRefreshToken);
      }
    } catch {
      // Clear local session state even if server revocation fails (e.g., already expired token).
    } finally {
      clearSession({ expired: false });
      setIsLoading(false);
    }
  }, [clearSession]);

  useEffect(() => {
    const unsubUnauthorized = onUnauthorized((detail) => {
      setUser(null);
      setSessionExpired(detail?.reason === 'expired');
      onClearCache?.();
    });
    const unsubRefreshed = onSessionRefreshed((data) => {
      if (data?.user) {
        setUser(data.user);
      }
      setSessionExpired(false);
    });
    return () => {
      unsubUnauthorized();
      unsubRefreshed();
    };
  }, [onClearCache]);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isLoading,
      sessionExpired,
      setIsLoading,
      establishSession,
      clearSession,
      clearSessionExpiredNotice,
      login,
      register,
      refreshSession,
      logout,
    }),
    [
      user,
      isLoading,
      sessionExpired,
      establishSession,
      clearSession,
      clearSessionExpiredNotice,
      login,
      register,
      refreshSession,
      logout,
    ],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
