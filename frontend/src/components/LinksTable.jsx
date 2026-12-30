import LinkRow from './LinkRow';

function SkeletonRows({ count = 5 }) {
  return Array.from({ length: count }).map((_, index) => (
    <tr key={`skeleton-${index}`} className="border-t border-slate-100">
      <td className="px-4 py-4 sm:px-6">
        <div className="h-4 w-24 animate-pulse rounded bg-slate-200" />
      </td>
      <td className="px-4 py-4">
        <div className="h-4 w-48 animate-pulse rounded bg-slate-200" />
      </td>
      <td className="px-4 py-4">
        <div className="h-5 w-16 animate-pulse rounded-full bg-slate-200" />
      </td>
      <td className="px-4 py-4 text-right">
        <div className="ml-auto h-4 w-8 animate-pulse rounded bg-slate-200" />
      </td>
      <td className="px-4 py-4">
        <div className="h-4 w-20 animate-pulse rounded bg-slate-200" />
      </td>
      <td className="px-4 py-4">
        <div className="h-4 w-24 animate-pulse rounded bg-slate-200" />
      </td>
      <td className="px-4 py-4 text-right sm:px-6">
        <div className="ml-auto h-6 w-36 animate-pulse rounded bg-slate-200" />
      </td>
    </tr>
  ));
}

export default function LinksTable({
  links,
  isLoading,
  hasActiveFilters,
  togglingId,
  onAnalytics,
  onEdit,
  onToggleActive,
  onDelete,
  onClearFilters,
}) {
  if (!isLoading && links.length === 0) {
    return (
      <div className="px-6 py-14 text-center">
        <h3 className="text-base font-semibold text-slate-900">
          {hasActiveFilters ? 'No matching links found' : 'No short links yet'}
        </h3>
        <p className="mt-1.5 text-sm text-slate-600">
          {hasActiveFilters
            ? 'Try adjusting your search query or status filter.'
            : 'Use the form above to shorten your first URL.'}
        </p>
        {hasActiveFilters && onClearFilters && (
          <button
            type="button"
            onClick={onClearFilters}
            className="mt-4 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
          >
            Clear filters
          </button>
        )}
      </div>
    );
  }

  return (
    <div className="overflow-x-auto">
      <table className="min-w-full border-collapse text-left">
        <thead>
          <tr className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <th scope="col" className="px-4 py-3 sm:px-6">
              Short URL
            </th>
            <th scope="col" className="px-4 py-3">
              Destination
            </th>
            <th scope="col" className="px-4 py-3">
              Status
            </th>
            <th scope="col" className="px-4 py-3 text-right">
              Clicks
            </th>
            <th scope="col" className="px-4 py-3">
              Created
            </th>
            <th scope="col" className="px-4 py-3">
              Expires
            </th>
            <th scope="col" className="px-4 py-3 text-right sm:px-6">
              Actions
            </th>
          </tr>
        </thead>
        <tbody aria-busy={isLoading} aria-label={isLoading ? 'Loading links' : 'Shortened links'}>
          {isLoading ? (
            <SkeletonRows />
          ) : (
            links.map((link) => (
              <LinkRow
                key={link.id}
                link={link}
                isToggling={togglingId === link.id}
                onAnalytics={onAnalytics}
                onEdit={onEdit}
                onToggleActive={onToggleActive}
                onDelete={onDelete}
              />
            ))
          )}
        </tbody>
      </table>
    </div>
  );
}
