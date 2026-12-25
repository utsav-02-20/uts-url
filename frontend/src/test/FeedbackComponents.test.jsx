import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import ErrorAlert from '../components/ErrorAlert';
import LoadingSpinner from '../components/LoadingSpinner';
import PageLoader from '../components/PageLoader';

describe('Feedback components', () => {
  it('renders accessible LoadingSpinner and PageLoader', () => {
    render(<LoadingSpinner size="sm" label="Fetching links" />);
    expect(screen.getByRole('status')).toHaveTextContent('Fetching links');

    render(<PageLoader message="Preparing workspace" />);
    expect(screen.getAllByRole('status').length).toBeGreaterThanOrEqual(2);
    expect(screen.getByText('Preparing workspace')).toBeInTheDocument();
  });

  it('renders ErrorAlert and invokes retry callback when provided', async () => {
    const user = userEvent.setup();
    const onRetry = vi.fn();

    render(<ErrorAlert title="Load failed" message="Network timeout" onRetry={onRetry} />);

    expect(screen.getByRole('alert')).toHaveTextContent('Load failed');
    expect(screen.getByRole('alert')).toHaveTextContent('Network timeout');

    await user.click(screen.getByRole('button', { name: /try again/i }));
    expect(onRetry).toHaveBeenCalledTimes(1);
  });
});
