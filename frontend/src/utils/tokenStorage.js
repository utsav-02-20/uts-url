/**
 * Stores short-lived JWT access and refresh tokens strictly in memory to avoid
 * exposing credentials via persistent browser storage (localStorage / sessionStorage).
 *
 * Note: For cross-tab/reload persistence without exposing refresh tokens to JavaScript,
 * migrate refresh-token transport to HttpOnly, Secure, SameSite cookies on the backend
 * (planned in Phase 14 Security Hardening).
 */
let accessToken = null;
let refreshToken = null;

const unauthorizedListeners = new Set();
const sessionRefreshedListeners = new Set();

export function getAccessToken() {
  return accessToken;
}

export function setAccessToken(token) {
  accessToken = token || null;
}

export function getRefreshToken() {
  return refreshToken;
}

export function setRefreshToken(token) {
  refreshToken = token || null;
}

export function setTokens({ accessToken: nextAccess, refreshToken: nextRefresh } = {}) {
  accessToken = nextAccess || null;
  if (nextRefresh !== undefined) {
    refreshToken = nextRefresh || null;
  }
}

export function clearAccessToken() {
  accessToken = null;
}

export function clearTokens() {
  accessToken = null;
  refreshToken = null;
}

export function onUnauthorized(listener) {
  unauthorizedListeners.add(listener);
  return () => {
    unauthorizedListeners.delete(listener);
  };
}

export function notifyUnauthorized(detail = { reason: 'expired' }) {
  unauthorizedListeners.forEach((listener) => listener(detail));
}

export function onSessionRefreshed(listener) {
  sessionRefreshedListeners.add(listener);
  return () => {
    sessionRefreshedListeners.delete(listener);
  };
}

export function notifySessionRefreshed(authData) {
  sessionRefreshedListeners.forEach((listener) => listener(authData));
}
