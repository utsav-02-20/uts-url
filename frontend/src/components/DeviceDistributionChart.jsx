import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';

const SLICE_COLORS = ['#4f46e5', '#0ea5e9', '#10b981', '#f59e0b', '#64748b'];

export default function DeviceDistributionChart({ data = [] }) {
  const total = data.reduce((sum, item) => sum + item.clicks, 0);

  return (
    <div className="rounded-xl border border-slate-200 bg-white p-4">
      <h3 className="text-sm font-semibold text-slate-900">Device distribution</h3>
      {data.length === 0 || total === 0 ? (
        <p className="py-8 text-center text-sm text-slate-500">No device data yet.</p>
      ) : (
        <div className="mt-4 flex flex-col items-center gap-4 sm:flex-row">
          <div className="h-44 w-44 shrink-0">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={data}
                  dataKey="clicks"
                  nameKey="label"
                  innerRadius={42}
                  outerRadius={70}
                  paddingAngle={2}
                >
                  {data.map((entry, index) => (
                    <Cell
                      key={entry.label}
                      fill={SLICE_COLORS[index % SLICE_COLORS.length]}
                    />
                  ))}
                </Pie>
                <Tooltip formatter={(value) => [value, 'Clicks']} />
              </PieChart>
            </ResponsiveContainer>
          </div>
          <ul className="w-full flex-1 space-y-2 text-xs">
            {data.map((item, index) => {
              const percent = Math.round((item.clicks / total) * 100);
              return (
                <li key={item.label} className="flex items-center justify-between gap-2">
                  <span className="flex items-center gap-2 font-medium text-slate-700">
                    <span
                      aria-hidden="true"
                      className="h-2.5 w-2.5 rounded-full"
                      style={{ backgroundColor: SLICE_COLORS[index % SLICE_COLORS.length] }}
                    />
                    {item.label}
                  </span>
                  <span className="font-semibold text-slate-900 tabular-nums">
                    {item.clicks.toLocaleString()} ({percent}%)
                  </span>
                </li>
              );
            })}
          </ul>
        </div>
      )}
    </div>
  );
}
