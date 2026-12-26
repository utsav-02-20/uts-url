export default function Pagination({
  page,
  size,
  totalElements,
  totalPages,
  first,
  last,
  onPageChange,
}) {
  if (totalElements === 0) {
    return null;
  }

  const start = page * size + 1;
  const end = Math.min((page + 1) * size, totalElements);

  return (
    <nav
      aria-label="Pagination"
      className="flex flex-col items-center justify-between gap-3 border-t border-slate-200 bg-white px-4 py-3 sm:flex-row sm:px-6"
    >
      <p className="text-sm text-slate-600">
        Showing <span className="font-semibold text-slate-900">{start}</span> to{' '}
        <span className="font-semibold text-slate-900">{end}</span> of{' '}
        <span className="font-semibold text-slate-900">{totalElements}</span> links
      </p>

      <div className="flex items-center gap-2">
        <button
          type="button"
          disabled={first || page <= 0}
          onClick={() => onPageChange(page - 1)}
          className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          Previous
        </button>
        <span className="px-2 text-sm text-slate-600">
          Page <span className="font-semibold text-slate-900">{page + 1}</span> of{' '}
          <span className="font-semibold text-slate-900">{Math.max(totalPages, 1)}</span>
        </span>
        <button
          type="button"
          disabled={last || page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
          className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          Next
        </button>
      </div>
    </nav>
  );
}
