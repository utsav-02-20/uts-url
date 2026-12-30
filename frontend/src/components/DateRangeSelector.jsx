const PRESETS = [
  { key: '7d', label: '7 days', days: 7 },
  { key: '30d', label: '30 days', days: 30 },
  { key: '90d', label: '90 days', days: 90 },
];

export default function DateRangeSelector({ value, onChange }) {
  const activePreset = value.preset || '30d';

  const selectPreset = (preset) => {
    const to = new Date();
    const from = new Date(to.getTime() - preset.days * 24 * 60 * 60 * 1000);
    onChange({
      preset: preset.key,
      from: from.toISOString(),
      to: to.toISOString(),
      customFrom: '',
      customTo: '',
    });
  };

  const handleCustomChange = (field, rawDate) => {
    const nextCustomFrom = field === 'customFrom' ? rawDate : value.customFrom || '';
    const nextCustomTo = field === 'customTo' ? rawDate : value.customTo || '';

    const next = {
      preset: 'custom',
      customFrom: nextCustomFrom,
      customTo: nextCustomTo,
      from: value.from,
      to: value.to,
    };

    if (nextCustomFrom && nextCustomTo) {
      const fromDate = new Date(`${nextCustomFrom}T00:00:00.000Z`);
      const toDate = new Date(`${nextCustomTo}T23:59:59.999Z`);
      if (!Number.isNaN(fromDate.getTime()) && !Number.isNaN(toDate.getTime()) && fromDate <= toDate) {
        next.from = fromDate.toISOString();
        next.to = toDate.toISOString();
      }
    }

    onChange(next);
  };

  return (
    <div className="flex flex-col gap-3 sm:flex-row sm:flex-wrap sm:items-end sm:justify-between">
      <div role="group" aria-label="Date range presets" className="inline-flex rounded-lg border border-slate-200 bg-slate-50 p-1">
        {PRESETS.map((preset) => {
          const isSelected = activePreset === preset.key;
          return (
            <button
              key={preset.key}
              type="button"
              aria-pressed={isSelected}
              onClick={() => selectPreset(preset)}
              className={`rounded-md px-3 py-1.5 text-xs font-semibold transition ${
                isSelected
                  ? 'bg-white text-indigo-700 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              {preset.label}
            </button>
          );
        })}
      </div>

      <div className="flex flex-wrap items-center gap-2">
        <label className="flex items-center gap-1.5 text-xs font-medium text-slate-600">
          <span>From</span>
          <input
            type="date"
            aria-label="Analytics start date"
            value={value.customFrom || ''}
            onChange={(event) => handleCustomChange('customFrom', event.target.value)}
            className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-800 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </label>
        <label className="flex items-center gap-1.5 text-xs font-medium text-slate-600">
          <span>To</span>
          <input
            type="date"
            aria-label="Analytics end date"
            value={value.customTo || ''}
            onChange={(event) => handleCustomChange('customTo', event.target.value)}
            className="rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-800 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </label>
      </div>
    </div>
  );
}
