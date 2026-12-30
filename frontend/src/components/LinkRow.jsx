import { useEffect, useRef, useState } from 'react';
import { formatDateTime, formatShortDate } from '../utils/dateUtils';
import { isSafeHttpUrl } from '../utils/urlValidation';
import UrlStatusBadge from './UrlStatusBadge';

export default function LinkRow({ link, isToggling, onAnalytics, onEdit, onToggleActive, onDelete }) {
  const [copied, setCopied] = useState(false);
  const resetTimerRef = useRef(null);

  useEffect(() => {
    return () => {
      if (resetTimerRef.current) {
        window.clearTimeout(resetTimerRef.current);
      }
    };
  }, []);

  const safeShortUrl = isSafeHttpUrl(link.shortUrl) ? link.shortUrl : '#';
  const safeOriginalUrl = isSafeHttpUrl(link.originalUrl) ? link.originalUrl : null;

  const handleCopy = async () => {
    try {
      if (!navigator.clipboard?.writeText) {
        return;
      }
      await navigator.clipboard.writeText(link.shortUrl);
      setCopied(true);
      if (resetTimerRef.current) {
        window.clearTimeout(resetTimerRef.current);
      }
      resetTimerRef.current = window.setTimeout(() => setCopied(false), 2000);
    } catch {
      // Ignore clipboard denial silently on compact row button.
    }
  };

  return (
    <tr className="border-t border-slate-100 transition hover:bg-slate-50/70">
      <td className="px-4 py-3.5 align-top whitespace-nowrap sm:px-6">
        <div className="flex items-center gap-2">
          <a
            href={safeShortUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="font-mono text-sm font-semibold text-indigo-600 hover:text-indigo-700 hover:underline"
          >
            /{link.shortCode}
          </a>
          <button
            type="button"
            onClick={handleCopy}
            aria-label={`Copy short URL for ${link.shortCode}`}
            className="rounded border border-slate-200 bg-white px-2 py-0.5 text-xs font-medium text-slate-600 transition hover:bg-slate-100 hover:text-slate-900"
          >
            {copied ? 'Copied' : 'Copy'}
          </button>
        </div>
        {link.customAlias && (
          <span className="mt-1 inline-block text-[11px] font-medium text-slate-400">
            Custom alias
          </span>
        )}
      </td>

      <td className="max-w-xs px-4 py-3.5 align-top">
        {safeOriginalUrl ? (
          <a
            href={safeOriginalUrl}
            target="_blank"
            rel="noopener noreferrer"
            title={link.originalUrl}
            className="block truncate text-sm text-slate-700 hover:text-slate-900 hover:underline"
          >
            {link.originalUrl}
          </a>
        ) : (
          <span className="block truncate text-sm text-slate-700" title={link.originalUrl}>
            {link.originalUrl}
          </span>
        )}
      </td>

      <td className="px-4 py-3.5 align-top whitespace-nowrap">
        <UrlStatusBadge active={link.active} expired={link.expired} />
      </td>

      <td className="px-4 py-3.5 text-right align-top text-sm font-semibold whitespace-nowrap text-slate-900 tabular-nums">
        {(link.clickCount ?? 0).toLocaleString()}
      </td>

      <td className="px-4 py-3.5 align-top text-sm whitespace-nowrap text-slate-600">
        {formatShortDate(link.createdAt)}
      </td>

      <td className="px-4 py-3.5 align-top text-sm whitespace-nowrap text-slate-600">
        {formatDateTime(link.expiresAt)}
      </td>

      <td className="px-4 py-3.5 text-right align-top whitespace-nowrap sm:px-6">
        <div className="inline-flex items-center gap-1.5">
          {onAnalytics && (
            <button
              type="button"
              onClick={() => onAnalytics(link)}
              className="rounded-md border border-indigo-200 bg-indigo-50 px-2.5 py-1 text-xs font-medium text-indigo-700 transition hover:bg-indigo-100"
            >
              Analytics
            </button>
          )}
          <button
            type="button"
            onClick={() => onEdit(link)}
            className="rounded-md border border-slate-200 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 transition hover:bg-slate-100"
          >
            Edit
          </button>
          <button
            type="button"
            disabled={isToggling}
            onClick={() => onToggleActive(link)}
            className={`rounded-md border px-2.5 py-1 text-xs font-medium transition disabled:opacity-50 ${
              link.active
                ? 'border-amber-200 bg-amber-50 text-amber-800 hover:bg-amber-100'
                : 'border-emerald-200 bg-emerald-50 text-emerald-800 hover:bg-emerald-100'
            }`}
          >
            {link.active ? 'Deactivate' : 'Activate'}
          </button>
          <button
            type="button"
            onClick={() => onDelete(link)}
            className="rounded-md border border-rose-200 bg-rose-50 px-2.5 py-1 text-xs font-medium text-rose-700 transition hover:bg-rose-100"
          >
            Delete
          </button>
        </div>
      </td>
    </tr>
  );
}
