import { useEffect, useRef, useState } from 'react';
import { QRCodeCanvas } from 'qrcode.react';
import { isSafeHttpUrl } from '../utils/urlValidation';

export default function ResultCard({ result }) {
  const [copyStatus, setCopyStatus] = useState('idle');
  const qrContainerRef = useRef(null);
  const resetTimerRef = useRef(null);

  useEffect(() => {
    setCopyStatus('idle');
    return () => {
      if (resetTimerRef.current) {
        window.clearTimeout(resetTimerRef.current);
      }
    };
  }, [result?.shortUrl]);

  if (!result) {
    return null;
  }

  const safeShortUrl = isSafeHttpUrl(result.shortUrl) ? result.shortUrl : '#';
  const safeOriginalUrl = isSafeHttpUrl(result.originalUrl) ? result.originalUrl : null;

  const handleCopy = async () => {
    try {
      if (!navigator.clipboard?.writeText) {
        throw new Error('Clipboard API unavailable');
      }
      await navigator.clipboard.writeText(result.shortUrl);
      setCopyStatus('copied');
      if (resetTimerRef.current) {
        window.clearTimeout(resetTimerRef.current);
      }
      resetTimerRef.current = window.setTimeout(() => setCopyStatus('idle'), 2500);
    } catch {
      setCopyStatus('error');
    }
  };

  const handleDownloadQr = () => {
    const canvas = qrContainerRef.current?.querySelector('canvas');
    if (!canvas) {
      return;
    }
    const dataUrl = canvas.toDataURL('image/png');
    const link = document.createElement('a');
    link.href = dataUrl;
    link.download = `qr-${result.shortCode}.png`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  };

  return (
    <section
      aria-label="Shortened URL result"
      className="rounded-2xl border border-emerald-200 bg-emerald-50/60 p-6 shadow-xs sm:p-8"
    >
      <div className="flex flex-col gap-6 md:flex-row md:items-center md:justify-between">
        <div className="min-w-0 flex-1 space-y-3">
          <div className="inline-flex items-center rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-800">
            Short link ready
          </div>

          <div className="flex flex-col gap-2 sm:flex-row sm:items-center">
            <a
              href={safeShortUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="truncate text-lg font-bold text-indigo-700 underline-offset-2 hover:underline"
            >
              {result.shortUrl}
            </a>
            <button
              type="button"
              onClick={handleCopy}
              className="inline-flex shrink-0 items-center justify-center rounded-lg bg-indigo-600 px-3.5 py-1.5 text-xs font-semibold text-white transition hover:bg-indigo-700"
            >
              {copyStatus === 'copied' ? 'Copied!' : 'Copy link'}
            </button>
          </div>

          {copyStatus === 'copied' && (
            <p role="status" className="text-xs font-medium text-emerald-700">
              Short URL copied to clipboard.
            </p>
          )}
          {copyStatus === 'error' && (
            <p role="alert" className="text-xs font-medium text-rose-700">
              Could not copy automatically. Please copy the link manually.
            </p>
          )}

          <p className="truncate text-sm text-slate-600">
            Destination:{' '}
            {safeOriginalUrl ? (
              <a
                href={safeOriginalUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="font-medium text-slate-800 hover:underline"
              >
                {result.originalUrl}
              </a>
            ) : (
              <span className="font-medium text-slate-800">{result.originalUrl}</span>
            )}
          </p>

          {result.expiresAt && (
            <p className="text-xs text-slate-500">
              Expires: {new Date(result.expiresAt).toLocaleString()}
            </p>
          )}
        </div>

        <div className="flex shrink-0 flex-col items-center gap-3 rounded-xl border border-slate-200 bg-white p-4">
          <div ref={qrContainerRef}>
            <QRCodeCanvas
              value={result.shortUrl}
              size={132}
              level="M"
              includeMargin
              title={`QR code for ${result.shortUrl}`}
            />
          </div>
          <button
            type="button"
            onClick={handleDownloadQr}
            className="w-full rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-50"
          >
            Download QR
          </button>
        </div>
      </div>
    </section>
  );
}
