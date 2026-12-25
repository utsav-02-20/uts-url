import { createContext, useCallback, useEffect, useMemo, useState } from 'react';
import {
  clearAccessToken,
  onUnauthorized,
  setAccessToken,
} from '../utils/tokenStorage';

export const AuthContext = createContext(null);

export function AuthProvider({ children, initialUser = null }) {
  const [user, setUser] = useState(initialUser);
  const [isLoading, setIsLoading] = useState(false);

  const clearSession = useCallback(() => {
    clearAccessToken();
    setUser(null);
  }, []);

  const establishSession = useCallback(({ accessToken, user: nextUser }) => {
    if (accessToken) {
      setAccessToken(accessToken);
    }
    setUser(nextUser || null);
  }, []);

  useEffect(() => {
    return onUnauthorized(() => {
      setUser(null);
    });
  }, []);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isLoading,
      setIsLoading,
      establishSession,
      clearSession,
    }),
    [user, isLoading, establishSession, clearSession],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
