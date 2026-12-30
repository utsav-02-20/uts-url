import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import AnalyticsDrawer from '../components/AnalyticsDrawer';
import { urlService } from '../services/urlService';

vi.mock('../services/urlService', () => ({
  urlService: {
    getUrlAnalytics: vi.fn(),
  },
}));

const SAMPLE_LINK = {
  id: 7,
  shortCode: 'promo27',
  shortUrl: 'http://localhost:8080/promo27',
  originalUrl: 'https://example.com/promo',
};

const SAMPLE_ANALYTICS = {
  urlId: 7,
  shortCode: 'promo27',
  totalClicks: 120,
  rangeClicks: 35,
  from: '2026-12-01T00:00:00Z',
  to: '2026-12-30T00:00:00Z',
  clicksOverTime: [
    { date: '2026-12-28', clicks: 15 },
    { date: '2026-12-29', clicks: 20 },
  ],
  topReferrers: [
    { label: 'google.com', clicks: 25 },
    { label: 'Direct', clicks: 10 },
  ],
  browsers: [
    { label: 'Chrome', clicks: 22 },
    { label: 'Firefox', clicks: 13 },
  ],
  devices: [
    { label: 'Desktop', clicks: 20 },
    { label: 'Mobile', clicks: 15 },
  ],
};

function renderDrawer(link = SAMPLE_LINK, onClose = vi.fn()) {
  const queryClient = new QueryClient({
    defaultOptions: { queries: { retry: false } },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <AnalyticsDrawer link={link} onClose={onClose} />
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.clearAllMocks();
});

describe('Phase 12 Analytics Frontend', () => {
  it('shows loading state and renders summary, referrers, browsers, and devices', async () => {
    let resolveAnalytics;
    urlService.getUrlAnalytics.mockReturnValue(
      new Promise((resolve) => {
        resolveAnalytics = resolve;
      }),
    );

    renderDrawer();
    expect(screen.getByText('Loading analytics...')).toBeInTheDocument();

    resolveAnalytics(SAMPLE_ANALYTICS);

    expect(await screen.findByText('120')).toBeInTheDocument();
    expect(screen.getByText('35')).toBeInTheDocument();
    expect(screen.getAllByText('google.com').length).toBeGreaterThanOrEqual(1);
    expect(screen.getByText('Chrome')).toBeInTheDocument();
    expect(screen.getByText('22 (63%)')).toBeInTheDocument();
    expect(screen.getByText('20 (57%)')).toBeInTheDocument();
    expect(screen.getByText('Clicks over time')).toBeInTheDocument();
  });

  it('refetches analytics when switching date range preset and closes cleanly', async () => {
    const user = userEvent.setup();
    const onClose = vi.fn();
    urlService.getUrlAnalytics.mockResolvedValue(SAMPLE_ANALYTICS);

    renderDrawer(SAMPLE_LINK, onClose);
    await screen.findByText('120');

    await user.click(screen.getByRole('button', { name: '7 days' }));
    await waitFor(() => {
      expect(urlService.getUrlAnalytics).toHaveBeenCalledTimes(2);
    });

    await user.click(screen.getByRole('button', { name: /close analytics drawer/i }));
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('renders error alert with retry when fetching analytics fails', async () => {
    const user = userEvent.setup();
    urlService.getUrlAnalytics
      .mockRejectedValueOnce({ normalized: { message: 'Analytics unavailable' } })
      .mockResolvedValueOnce(SAMPLE_ANALYTICS);

    renderDrawer();
    expect(await screen.findByRole('alert')).toHaveTextContent('Analytics unavailable');

    await user.click(screen.getByRole('button', { name: /try again/i }));
    expect(await screen.findByText('120')).toBeInTheDocument();
  });

  it('renders graceful empty states when no clicks occurred in range', async () => {
    urlService.getUrlAnalytics.mockResolvedValue({
      ...SAMPLE_ANALYTICS,
      totalClicks: 0,
      rangeClicks: 0,
      clicksOverTime: [{ date: '2026-12-29', clicks: 0 }],
      topReferrers: [],
      browsers: [],
      devices: [],
    });

    renderDrawer();
    expect(await screen.findByText(/no clicks recorded in this date range/i)).toBeInTheDocument();
    expect(screen.getByText(/no referrer data yet/i)).toBeInTheDocument();
    expect(screen.getByText(/no device data yet/i)).toBeInTheDocument();
    expect(screen.getByText(/no browser data yet/i)).toBeInTheDocument();
  });
});
