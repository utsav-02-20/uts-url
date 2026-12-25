import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';
import { clearTokens } from '../utils/tokenStorage';

afterEach(() => {
  cleanup();
  clearTokens();
});
