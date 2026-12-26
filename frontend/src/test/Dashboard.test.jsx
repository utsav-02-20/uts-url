import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '../context/AuthContext';
import DashboardPage from '../pages/DashboardPage';
import { urlService } from '../services/urlService';

vi.mock('../services/urlService', () => ({
  urlService: {
    createUrl: vi.fn(),
    listUrls: vi.fn(),
    getUrlDetails: vi.fn(),
    updateUrl: vi.fn(),
    deleteUrl: vi.fn(),
  },
}));

const SAMPLE_LINKS = [
  {
    id: 1,
    shortCode: 'alpha01',
    shortUrl: 'http://localhost:8080/alpha01',
    originalUrl: 'https://example.com/alpha',
    customAlias: true,
    active: true,
    expired: false,
    expiresAt: '2030-05-01T12:00:00Z',
    clickCount: 42,
    createdAt: '2026-12-01T10:00:00Z',
    updatedAt: '2026-12-01T10:00:00Z',
  },
  {
    id: 2,
    shortCode: 'beta02',
    shortUrl: 'http://localhost:8080/beta02',
    originalUrl: 'https://example.com/beta',
    customAlias: false,
    active: false,
    expired: false,
    expiresAt: null,
    clickCount: 7,
    createdAt: '2026-12-02T10:00:00Z',
    updatedAt: '2026-12-02T10:00:00Z',
  },
  {
    id: 3,
    shortCode: 'gamma03',
    shortUrl: 'http://localhost:8080/gamma03',
    originalUrl: 'https://example.com/gamma',
    customAlias: false,
    active: true,
    expired: true,
    expiresAt: '2025-01-01T00:00:00Z',
    clickCount: 15,
    createdAt: '2026-12-03T10:00:00Z',
    updatedAt: '2026-12-03T10:00:00Z',
  },
];

function renderDashboard() {
  const queryClient = new QueryClient({
    defaultOptions: {
      queries: { retry: false },
      mutations: { retry: false },
    },
  });

  return render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider initialUser={{ id: 1, email: 'alice@example.com', fullName: 'Alice' }}>
        <MemoryRouter>
          <DashboardPage />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

beforeEach(() => {
  vi.clearAllMocks();
});

describe('Phase 10 Links Dashboard', () => {
  it('shows loading skeleton while fetching and then renders links, badges, and click counts', async () => {
    let resolveList;
    urlService.listUrls.mockReturnValue(
      new Promise((resolve) => {
        resolveList = resolve;
      }),
    );

    renderDashboard();
    expect(screen.getByLabelText('Loading links')).toHaveAttribute('aria-busy', 'true');

    resolveList({
      content: SAMPLE_LINKS,
      page: 0,
      size: 10,
      totalElements: 3,
      totalPages: 1,
      first: true,
      last: true,
    });

    expect(await screen.findByText('/alpha01')).toBeInTheDocument();
    expect(screen.getByText('https://example.com/alpha')).toBeInTheDocument();
    expect(screen.getByText('42')).toBeInTheDocument();
    expect(screen.getByText('Active')).toBeInTheDocument();
    expect(screen.getByText('Inactive')).toBeInTheDocument();
    expect(screen.getByText('Expired')).toBeInTheDocument();
  });

  it('renders empty state when user has no links yet', async () => {
    urlService.listUrls.mockResolvedValue({
      content: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
      first: true,
      last: true,
    });

    renderDashboard();
    expect(await screen.findByText('No short links yet')).toBeInTheDocument();
  });

  it('supports server-side search, status filter, sorting, and pagination', async () => {
    const user = userEvent.setup();
    urlService.listUrls.mockResolvedValue({
      content: SAMPLE_LINKS,
      page: 0,
      size: 10,
      totalElements: 25,
      totalPages: 3,
      first: true,
      last: false,
    });

    renderDashboard();
    await screen.findByText('/alpha01');

    await user.click(screen.getByRole('button', { name: 'Next' }));
    await waitFor(() => {
      expect(urlService.listUrls).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 1, size: 10, sortBy: 'createdAt', sortDir: 'desc' }),
      );
    });

    await user.selectOptions(screen.getByLabelText('Filter by status'), 'active');
    await waitFor(() => {
      expect(urlService.listUrls).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, active: true }),
      );
    });

    await user.selectOptions(screen.getByLabelText('Sort links by'), 'clickCount');
    await user.click(screen.getByRole('button', { name: /sort direction/i }));
    await waitFor(() => {
      expect(urlService.listUrls).toHaveBeenLastCalledWith(
        expect.objectContaining({ page: 0, sortBy: 'clickCount', sortDir: 'asc' }),
      );
    });

    await user.type(screen.getByLabelText('Search links'), 'alpha');
    await waitFor(
      () => {
        expect(urlService.listUrls).toHaveBeenLastCalledWith(
          expect.objectContaining({ page: 0, search: 'alpha' }),
        );
      },
      { timeout: 1500 },
    );
  });

  it('toggles status, edits expiration via modal, and soft-deletes via confirmation dialog', async () => {
    const user = userEvent.setup();
    urlService.listUrls.mockResolvedValue({
      content: [SAMPLE_LINKS[0]],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true,
    });
    urlService.updateUrl.mockResolvedValue({ ...SAMPLE_LINKS[0], active: false });
    urlService.deleteUrl.mockResolvedValue();

    renderDashboard();
    await screen.findByText('/alpha01');

    // Quick deactivate button.
    await user.click(screen.getByRole('button', { name: 'Deactivate' }));
    await waitFor(() => {
      expect(urlService.updateUrl).toHaveBeenCalledWith(1, { active: false });
    });

    // Edit modal: clear expiration.
    await user.click(screen.getByRole('button', { name: 'Edit' }));
    expect(screen.getByRole('dialog')).toBeInTheDocument();
    await user.click(screen.getByLabelText(/remove expiration/i));
    await user.click(screen.getByRole('button', { name: 'Save changes' }));
    await waitFor(() => {
      expect(urlService.updateUrl).toHaveBeenCalledWith(1, { clearExpiration: true });
    });

    // Delete confirmation dialog.
    await user.click(screen.getByRole('button', { name: 'Delete' }));
    expect(screen.getByRole('dialog')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Delete link' }));
    await waitFor(() => {
      expect(urlService.deleteUrl).toHaveBeenCalledWith(1);
    });
  });

  it('shows error alert with retry when loading links fails', async () => {
    const user = userEvent.setup();
    urlService.listUrls
      .mockRejectedValueOnce({ normalized: { message: 'Server unavailable' } })
      .mockResolvedValueOnce({
        content: [SAMPLE_LINKS[0]],
        page: 0,
        size: 10,
        totalElements: 1,
        totalPages: 1,
        first: true,
        last: true,
      });

    renderDashboard();
    expect(await screen.findByRole('alert')).toHaveTextContent('Server unavailable');

    await user.click(screen.getByRole('button', { name: /try again/i }));
    expect(await screen.findByText('/alpha01')).toBeInTheDocument();
  });
});
