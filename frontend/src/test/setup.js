import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';
import { clearAccessToken } from '../utils/tokenStorage';

afterEach(() => {
  cleanup();
  clearAccessToken();
});
