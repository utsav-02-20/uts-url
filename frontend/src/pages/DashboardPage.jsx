import { useEffect, useState } from 'react';
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import AnalyticsDrawer from '../components/AnalyticsDrawer';
import DeleteConfirmationDialog from '../components/DeleteConfirmationDialog';
import EditUrlModal from '../components/EditUrlModal';
import ErrorAlert from '../components/ErrorAlert';
import LinksTable from '../components/LinksTable';
import Pagination from '../components/Pagination';
import ResultCard from '../components/ResultCard';
import SearchBar from '../components/SearchBar';
import ShortenForm from '../components/ShortenForm';
import { urlService } from '../services/urlService';
import { extractApiError } from '../utils/errorUtils';

const PAGE_SIZE = 10;

export default function DashboardPage() {
  const queryClient = useQueryClient();

  const [latestResult, setLatestResult] = useState(null);
  const [searchInput, setSearchInput] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('all');
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDir, setSortDir] = useState('desc');
  const [page, setPage] = useState(0);

  const [editingLink, setEditingLink] = useState(null);
  const [deletingLink, setDeletingLink] = useState(null);
  const [analyticsLink, setAnalyticsLink] = useState(null);
  const [actionError, setActionError] = useState(null);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedSearch(searchInput.trim());
      setPage(0);
    }, 300);
    return () => window.clearTimeout(timer);
  }, [searchInput]);

  const queryParams = {
    page,
    size: PAGE_SIZE,
    sortBy,
    sortDir,
    ...(debouncedSearch ? { search: debouncedSearch } : {}),
    ...(statusFilter === 'active' ? { active: true } : {}),
    ...(statusFilter === 'inactive' ? { active: false } : {}),
  };

  const linksQuery = useQuery({
    queryKey: ['urls', queryParams],
    queryFn: () => urlService.listUrls(queryParams),
    placeholderData: keepPreviousData,
  });

  const updateMutation = useMutation({
    mutationFn: ({ id, payload }) => urlService.updateUrl(id, payload),
    onSuccess: () => {
      setEditingLink(null);
      setActionError(null);
      queryClient.invalidateQueries({ queryKey: ['urls'] });
    },
    onError: (error) => {
      const normalized = error.normalized || extractApiError(error);
      setActionError(normalized.message);
    },
  });

  const toggleStatusMutation = useMutation({
    mutationFn: ({ id, active }) => urlService.updateUrl(id, { active }),
    onSuccess: () => {
      setActionError(null);
      queryClient.invalidateQueries({ queryKey: ['urls'] });
    },
    onError: (error) => {
      const normalized = error.normalized || extractApiError(error);
      setActionError(normalized.message);
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (id) => urlService.deleteUrl(id),
    onSuccess: () => {
      const currentItemsCount = linksQuery.data?.content?.length ?? 0;
      setDeletingLink(null);
      setActionError(null);
      if (currentItemsCount === 1 && page > 0) {
        setPage((prev) => prev - 1);
      }
      queryClient.invalidateQueries({ queryKey: ['urls'] });
    },
    onError: (error) => {
      const normalized = error.normalized || extractApiError(error);
      setActionError(normalized.message);
    },
  });

  const pageData = linksQuery.data || {
    content: [],
    page,
    size: PAGE_SIZE,
    totalElements: 0,
    totalPages: 0,
    first: true,
    last: true,
  };

  const hasActiveFilters = Boolean(debouncedSearch) || statusFilter !== 'all';

  const handleClearFilters = () => {
    setSearchInput('');
    setDebouncedSearch('');
    setStatusFilter('all');
    setPage(0);
  };

  const handleCreated = (data) => {
    setLatestResult(data);
    setPage(0);
    queryClient.invalidateQueries({ queryKey: ['urls'] });
  };

  return (
    <section className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">Links Dashboard</h1>
        <p className="mt-1 text-sm text-slate-600">
          Shorten new URLs and manage, search, pause, or remove your existing links.
        </p>
      </div>

      <ShortenForm onCreated={handleCreated} />
      <ResultCard result={latestResult} />

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xs">
        <div className="space-y-4 border-b border-slate-200 px-4 py-4 sm:px-6">
          <div className="flex flex-col gap-1 sm:flex-row sm:items-center sm:justify-between">
            <h2 className="text-base font-semibold text-slate-900">Your links</h2>
            {!linksQuery.isLoading && (
              <span className="text-sm text-slate-500">
                {pageData.totalElements} {pageData.totalElements === 1 ? 'link' : 'links'}
              </span>
            )}
          </div>

          <div className="flex flex-col gap-3 lg:flex-row lg:items-center">
            <SearchBar
              value={searchInput}
              onChange={setSearchInput}
              onClear={() => {
                setSearchInput('');
                setDebouncedSearch('');
                setPage(0);
              }}
            />

            <div className="flex flex-wrap items-center gap-2">
              <select
                aria-label="Filter by status"
                value={statusFilter}
                onChange={(event) => {
                  setStatusFilter(event.target.value);
                  setPage(0);
                }}
                className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 shadow-xs focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500"
              >
                <option value="all">All statuses</option>
                <option value="active">Active only</option>
                <option value="inactive">Inactive only</option>
              </select>

              <select
                aria-label="Sort links by"
                value={sortBy}
                onChange={(event) => {
                  setSortBy(event.target.value);
                  setPage(0);
                }}
                className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 shadow-xs focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500"
              >
                <option value="createdAt">Created date</option>
                <option value="updatedAt">Updated date</option>
                <option value="clickCount">Click count</option>
                <option value="expiresAt">Expiration date</option>
                <option value="shortCode">Short code</option>
              </select>

              <button
                type="button"
                aria-label={`Sort direction: ${sortDir === 'asc' ? 'Ascending' : 'Descending'}`}
                onClick={() => {
                  setSortDir((prev) => (prev === 'asc' ? 'desc' : 'asc'));
                  setPage(0);
                }}
                className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 shadow-xs transition hover:bg-slate-50"
              >
                {sortDir === 'asc' ? '↑ Asc' : '↓ Desc'}
              </button>
            </div>
          </div>

          {actionError && !editingLink && !deletingLink && (
            <ErrorAlert title="Action failed" message={actionError} />
          )}
        </div>

        {linksQuery.isError ? (
          <div className="p-6">
            <ErrorAlert
              title="Could not load your links"
              message={(linksQuery.error?.normalized || extractApiError(linksQuery.error)).message}
              onRetry={() => linksQuery.refetch()}
            />
          </div>
        ) : (
          <>
            <LinksTable
              links={pageData.content}
              isLoading={linksQuery.isLoading}
              hasActiveFilters={hasActiveFilters}
              togglingId={
                toggleStatusMutation.isPending ? toggleStatusMutation.variables?.id : null
              }
              onAnalytics={(link) => setAnalyticsLink(link)}
              onEdit={(link) => {
                setActionError(null);
                setEditingLink(link);
              }}
              onToggleActive={(link) => {
                setActionError(null);
                toggleStatusMutation.mutate({ id: link.id, active: !link.active });
              }}
              onDelete={(link) => {
                setActionError(null);
                setDeletingLink(link);
              }}
              onClearFilters={handleClearFilters}
            />
            <Pagination
              page={pageData.page}
              size={pageData.size}
              totalElements={pageData.totalElements}
              totalPages={pageData.totalPages}
              first={pageData.first}
              last={pageData.last}
              onPageChange={setPage}
            />
          </>
        )}
      </div>

      <EditUrlModal
        link={editingLink}
        isSaving={updateMutation.isPending}
        error={editingLink ? actionError : null}
        onClose={() => {
          setEditingLink(null);
          setActionError(null);
        }}
        onSave={(id, payload) => updateMutation.mutate({ id, payload })}
      />

      <DeleteConfirmationDialog
        link={deletingLink}
        isDeleting={deleteMutation.isPending}
        error={deletingLink ? actionError : null}
        onCancel={() => {
          setDeletingLink(null);
          setActionError(null);
        }}
        onConfirm={(id) => deleteMutation.mutate(id)}
      />

      <AnalyticsDrawer
        link={analyticsLink}
        onClose={() => setAnalyticsLink(null)}
      />
    </section>
  );
}
