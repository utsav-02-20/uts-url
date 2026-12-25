import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import ErrorFallback from '../components/ErrorFallback';
import ResultCard from '../components/ResultCard';
import ShortenForm from '../components/ShortenForm';
import { AuthProvider } from '../context/AuthContext';
import ExpiredPage from '../pages/ExpiredPage';
import { urlService } from '../services/urlService';

vi.mock('../services/urlService', () => ({
  urlService: {
    createUrl: vi.fn(),
  },
}));

function renderWithQuery(ui) {
  const queryClient = new QueryClient({
    defaultOptions: { mutations: { retry: false } },
  });
  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter>{ui}</MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.clearAllMocks();
});

describe('Phase 9 URL Shortener Frontend', () => {
  it('validates invalid URLs, schemes, custom aliases, and past expiration before submitting', async () => {
    const user = userEvent.setup();
    renderWithQuery(<ShortenForm />);

    await user.click(screen.getByRole('button', { name: /shorten url/i }));
    expect(screen.getByText(/please enter a url to shorten/i)).toBeInTheDocument();

    await user.type(screen.getByLabelText(/long url/i), 'javascript:alert(1)');
    await user.type(screen.getByLabelText(/custom alias/i), 'a');
    await user.type(screen.getByLabelText(/expiration date/i), '2020-01-01T10:00');
    await user.click(screen.getByRole('button', { name: /shorten url/i }));

    expect(screen.getByText(/only http and https urls are allowed/i)).toBeInTheDocument();
    expect(screen.getByText(/between 3 and 32 characters/i)).toBeInTheDocument();
    expect(screen.getByText(/must be in the future/i)).toBeInTheDocument();
    expect(urlService.createUrl).not.toHaveBeenCalled();
  });

  it('submits valid URL with custom alias and future expiration and invokes onCreated', async () => {
    const user = userEvent.setup();
    const onCreated = vi.fn();
    const createdRecord = {
      id: 99,
      shortCode: 'launch27',
      shortUrl: 'http://localhost:8080/launch27',
      originalUrl: 'https://example.com/product',
      expiresAt: '2030-06-15T12:00:00.000Z',
    };
    urlService.createUrl.mockResolvedValue({ data: createdRecord, replayed: false });

    renderWithQuery(<ShortenForm onCreated={onCreated} />);

    await user.type(screen.getByLabelText(/long url/i), 'https://example.com/product');
    await user.type(screen.getByLabelText(/custom alias/i), 'launch27');
    await user.type(screen.getByLabelText(/expiration date/i), '2030-06-15T12:00');
    await user.click(screen.getByRole('button', { name: /shorten url/i }));

    await waitFor(() => {
      expect(onCreated).toHaveBeenCalledWith(createdRecord, false);
    });
    expect(urlService.createUrl).toHaveBeenCalledTimes(1);
    const [payload, idempotencyKey] = urlService.createUrl.mock.calls[0];
    expect(payload.originalUrl).toBe('https://example.com/product');
    expect(payload.customAlias).toBe('launch27');
    expect(payload.expiresAt).toBeTruthy();
    expect(idempotencyKey).toBeTruthy();
  });

  it('renders ResultCard with copy feedback and downloadable QR code', async () => {
    const user = userEvent.setup();
    const writeText = vi.fn().mockResolvedValue();
    Object.defineProperty(navigator, 'clipboard', {
      value: { writeText },
      configurable: true,
    });

    const toDataUrlSpy = vi
      .spyOn(HTMLCanvasElement.prototype, 'toDataURL')
      .mockReturnValue('data:image/png;base64,fake');
    const anchorClickSpy = vi
      .spyOn(HTMLAnchorElement.prototype, 'click')
      .mockImplementation(() => {});

    const result = {
      shortCode: 'AbC1234',
      shortUrl: 'http://localhost:8080/AbC1234',
      originalUrl: 'https://example.com/target',
      expiresAt: '2030-01-01T00:00:00Z',
    };

    try {
      renderWithQuery(<ResultCard result={result} />);

      expect(screen.getByRole('link', { name: result.shortUrl })).toHaveAttribute('href', result.shortUrl);

      await user.click(screen.getByRole('button', { name: /copy link/i }));
      await waitFor(() => {
        expect(writeText).toHaveBeenCalledWith(result.shortUrl);
      });
      expect(screen.getByRole('button', { name: /copied!/i })).toBeInTheDocument();

      await user.click(screen.getByRole('button', { name: /download qr/i }));
      expect(toDataUrlSpy).toHaveBeenCalledWith('image/png');
      expect(anchorClickSpy).toHaveBeenCalledTimes(1);
    } finally {
      toDataUrlSpy.mockRestore();
      anchorClickSpy.mockRestore();
    }
  });

  it('renders contextual ErrorFallback messages for duplicate alias and network errors', async () => {
    const user = userEvent.setup();
    const onRetry = vi.fn();

    const { rerender } = render(
      <ErrorFallback error={{ code: 'DUPLICATE_RESOURCE', status: 409, message: 'Alias taken' }} />,
    );
    expect(screen.getByRole('alert')).toHaveTextContent('Custom alias unavailable');

    rerender(
      <ErrorFallback
        error={{ code: 'NETWORK_ERROR', message: 'Network down' }}
        onRetry={onRetry}
      />,
    );
    expect(screen.getByRole('alert')).toHaveTextContent('Connection error');
    await user.click(screen.getByRole('button', { name: /retry/i }));
    expect(onRetry).toHaveBeenCalledTimes(1);
  });

  it('renders ExpiredPage with clear navigation back to the app', () => {
    renderWithQuery(<ExpiredPage />);
    expect(screen.getByRole('heading', { name: /short link has expired/i })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: /back to home/i })).toHaveAttribute('href', '/');
  });
});
