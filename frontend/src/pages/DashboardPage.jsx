import { useState } from 'react';
import ResultCard from '../components/ResultCard';
import ShortenForm from '../components/ShortenForm';

export default function DashboardPage() {
  const [latestResult, setLatestResult] = useState(null);

  return (
    <section className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">Links Dashboard</h1>
        <p className="mt-1 text-sm text-slate-600">
          Shorten new URLs below. Full link table, search, and management controls arrive in Phase 10.
        </p>
      </div>

      <ShortenForm onCreated={(data) => setLatestResult(data)} />
      <ResultCard result={latestResult} />

      <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-10 text-center text-sm text-slate-500">
        Your saved links table will appear here in Phase 10.
      </div>
    </section>
  );
}
