export default function BrowserDistributionList({ data = [] }) {
  const total = data.reduce((sum, item) => sum + item.clicks, 0);

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4">
      <h3 className="text-sm font-semibold text-slate-900">Browser distribution</h3>
      {data.length === 0 || total === 0 ? (
        <p className="py-6 text-center text-sm text-slate-500">No browser data yet.</p>
      ) : (
        <ul className="mt-4 space-y-3">
          {data.map((item) => {
            const percent = Math.round((item.clicks / total) * 100);
            return (
              <li key={item.label} className="space-y-1">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-medium text-slate-700">{item.label}</span>
                  <span className="font-semibold text-slate-900 tabular-nums">
                    {item.clicks.toLocaleString()} ({percent}%)
                  </span>
                </div>
                <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                  <div
                    className="h-full rounded-full bg-indigo-500 transition-all"
                    style={{ width: `${percent}%` }}
                  />
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
