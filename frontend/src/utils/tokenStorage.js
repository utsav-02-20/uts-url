/**
 * Stores the short-lived JWT access token in memory only to avoid exposing
 * credentials via persistent browser storage (localStorage / sessionStorage).
 */
let accessToken = null;
const unauthorizedListeners = new Set();

export function getAccessToken() {
  return accessToken;
}

export function setAccessToken(token) {
  accessToken = token || null;
}

export function clearAccessToken() {
  accessToken = null;
}

export function onUnauthorized(listener) {
  unauthorizedListeners.add(listener);
  return () => {
    unauthorizedListeners.delete(listener);
  };
}

export function notifyUnauthorized() {
  unauthorizedListeners.forEach((listener) => listener());
}
