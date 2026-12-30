import { useEffect, useRef, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { urlService } from '../services/urlService';
import { extractApiError } from '../utils/errorUtils';
import AnalyticsSummary from './AnalyticsSummary';
import BrowserDistributionList from './BrowserDistributionList';
import ClicksOverTimeChart from './ClicksOverTimeChart';
import DateRangeSelector from './DateRangeSelector';
import DeviceDistributionChart from './DeviceDistributionChart';
import ErrorAlert from './ErrorAlert';
import PageLoader from './PageLoader';
import ReferrerChart from './ReferrerChart';

function createDefaultRange() {
  const to = new Date();
  const from = new Date(to.getTime() - 30 * 24 * 60 * 60 * 1000);
  return {
    preset: '30d',
    from: from.toISOString(),
    to: to.toISOString(),
    customFrom: '',
    customTo: '',
  };
}

export default function AnalyticsDrawer({ link, onClose }) {
  const [range, setRange] = useState(createDefaultRange);
  const lastLinkIdRef = useRef(link?.id ?? null);

  useEffect(() => {
    const nextId = link?.id ?? null;
    if (nextId && nextId !== lastLinkIdRef.current) {
      lastLinkIdRef.current = nextId;
      setRange(createDefaultRange());
    } else if (!nextId) {
      lastLinkIdRef.current = null;
    }
  }, [link?.id]);

  useEffect(() => {
    if (!link) {
      return undefined;
    }
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [link, onClose]);

  const analyticsQuery = useQuery({
    queryKey: ['url-analytics', link?.id, range.from, range.to],
    queryFn: () => urlService.getUrlAnalytics(link.id, { from: range.from, to: range.to }),
    enabled: Boolean(link?.id),
  });

  if (!link) {
    return null;
  }

  return (
    <div
      className="fixed inset-0 z-50 flex justify-end bg-slate-900/50 backdrop-blur-[1px]"
      role="presentation"
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          onClose();
        }
      }}
    >
      <aside
        role="dialog"
        aria-modal="true"
        aria-labelledby="analytics-drawer-title"
        className="flex h-full w-full max-w-2xl flex-col bg-slate-50 shadow-2xl"
      >
        <div className="flex items-start justify-between gap-4 border-b border-slate-200 bg-white px-6 py-4">
          <div className="min-w-0">
            <h2 id="analytics-drawer-title" className="text-lg font-bold text-slate-900">
              Link analytics
            </h2>
            <p className="mt-0.5 truncate text-sm text-slate-600">
              <span className="font-mono font-semibold text-indigo-600">/{link.shortCode}</span>
              {' · '}
              <span>{link.originalUrl}</span>
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close analytics drawer"
            className="rounded-lg p-2 text-slate-500 transition hover:bg-slate-100 hover:text-slate-900"
          >
            <svg
              className="h-5 w-5"
              fill="none"
              viewBox="0 0 24 24"
              strokeWidth="2"
              stroke="currentColor"
              aria-hidden="true"
            >
              <path strokeLinecap="round" strokeLinejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <div className="flex-1 space-y-5 overflow-y-auto p-6">
          <div className="rounded-xl border border-slate-200 bg-white p-4">
            <DateRangeSelector value={range} onChange={setRange} />
          </div>

          {analyticsQuery.isLoading ? (
            <PageLoader message="Loading analytics..." />
          ) : analyticsQuery.isError ? (
            <ErrorAlert
              title="Could not load analytics"
              message={(analyticsQuery.error?.normalized || extractApiError(analyticsQuery.error)).message}
              onRetry={() => analyticsQuery.refetch()}
            />
          ) : (
            <div className="space-y-5">
              <AnalyticsSummary analytics={analyticsQuery.data} />
              <ClicksOverTimeChart data={analyticsQuery.data?.clicksOverTime} />
              <div className="grid gap-5 md:grid-cols-2">
                <ReferrerChart data={analyticsQuery.data?.topReferrers} />
                <div className="space-y-5">
                  <DeviceDistributionChart data={analyticsQuery.data?.devices} />
                  <BrowserDistributionList data={analyticsQuery.data?.browsers} />
                </div>
              </div>
            </div>
          )}
        </div>
      </aside>
    </div>
  );
}
