export default function AnalyticsSummary({ analytics }) {
  const topReferrer = analytics?.topReferrers?.[0]?.label || '—';
  const topDevice = analytics?.devices?.[0]?.label || '—';

  const cards = [
    { label: 'Total clicks', value: (analytics?.totalClicks ?? 0).toLocaleString() },
    { label: 'Clicks in range', value: (analytics?.rangeClicks ?? 0).toLocaleString() },
    { label: 'Top referrer', value: topReferrer },
    { label: 'Top device', value: topDevice },
  ];

  return (
    <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
      {cards.map((card) => (
        <div
          key={card.label}
          className="rounded-xl border border-slate-200 bg-slate-50/70 p-4"
        >
          <p className="text-xs font-medium text-slate-500">{card.label}</p>
          <p
            title={card.value}
            className="mt-1 truncate text-lg font-bold text-slate-900 tabular-nums"
          >
            {card.value}
          </p>
        </div>
      ))}
    </div>
  );
}
