import { FormEvent, useState } from 'react';
import {
  IndexLogDto,
  UtilityApartmentDto,
  createIndexLog,
  deleteIndexLog,
  updateIndexLog,
} from '../../api/utilities';
import MonthPicker from '../MonthPicker';

interface IndexLogsTabProps {
  isAdmin: boolean;
  logs: IndexLogDto[];
  apartments: UtilityApartmentDto[];
  apartmentFilter: string;
  monthFilter: string;
  onFilterChange: (next: { apartmentId: string; month: string }) => void;
  onMutated: (message: string) => Promise<void>;
  onError: (err: unknown) => void;
}

function todayIso(): string {
  return new Date().toISOString().slice(0, 10);
}

export default function IndexLogsTab({
  isAdmin,
  logs,
  apartments,
  apartmentFilter,
  monthFilter,
  onFilterChange,
  onMutated,
  onError,
}: IndexLogsTabProps) {
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [apartmentId, setApartmentId] = useState('');
  const [coldWaterIndex, setColdWaterIndex] = useState('');
  const [hotWaterIndex, setHotWaterIndex] = useState('');
  const [submittedOn, setSubmittedOn] = useState(todayIso());
  const [submitting, setSubmitting] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const resetForm = () => {
    setShowForm(false);
    setEditingId(null);
    setApartmentId('');
    setColdWaterIndex('');
    setHotWaterIndex('');
    setSubmittedOn(todayIso());
  };

  const openCreate = () => {
    setEditingId(null);
    setApartmentId(apartmentFilter || apartments[0]?.id || '');
    setColdWaterIndex('');
    setHotWaterIndex('');
    setSubmittedOn(todayIso());
    setShowForm(true);
  };

  const openEdit = (log: IndexLogDto) => {
    setEditingId(log.id);
    setApartmentId(log.apartmentId);
    setColdWaterIndex(String(log.coldWaterIndex));
    setHotWaterIndex(String(log.hotWaterIndex));
    setSubmittedOn(log.submittedOn);
    setShowForm(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const payload = {
      apartmentId,
      coldWaterIndex: Number(coldWaterIndex),
      hotWaterIndex: Number(hotWaterIndex),
      submittedOn,
    };
    setSubmitting(true);
    try {
      if (editingId) {
        await updateIndexLog(editingId, payload);
        resetForm();
        await onMutated('Meter reading updated.');
      } else {
        await createIndexLog(payload);
        resetForm();
        await onMutated('Meter reading submitted.');
      }
    } catch (err) {
      onError(err);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: string) => {
    setDeletingId(id);
    try {
      await deleteIndexLog(id);
      setConfirmDeleteId(null);
      await onMutated('Meter reading deleted.');
    } catch (err) {
      onError(err);
    } finally {
      setDeletingId(null);
    }
  };

  const hasFilters = apartmentFilter !== '' || monthFilter !== '';

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          {(isAdmin || apartments.length > 1) && (
            <select
              aria-label="Filter readings by apartment"
              value={apartmentFilter}
              onChange={(e) => onFilterChange({ apartmentId: e.target.value, month: monthFilter })}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
            >
              <option value="">All accessible apartments</option>
              {apartments.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.entranceName} · Ap. {a.apartmentNumber}
                </option>
              ))}
            </select>
          )}

          <MonthPicker
            value={monthFilter}
            onChange={(month) => onFilterChange({ apartmentId: apartmentFilter, month })}
            placeholder="Filter by month"
            ariaLabel="Filter readings by month"
            clearable
          />

          {hasFilters && (
            <button
              type="button"
              onClick={() => onFilterChange({ apartmentId: '', month: '' })}
              className="rounded-lg border border-slate-300 px-3 py-2 text-xs font-medium text-slate-600 hover:bg-slate-50"
            >
              Clear Filters
            </button>
          )}
        </div>

        <button
          type="button"
          onClick={() => (showForm && !editingId ? resetForm() : openCreate())}
          className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700"
        >
          {showForm && !editingId ? 'Close Form' : '+ Submit Reading'}
        </button>
      </div>

      {showForm && (
        <form
          onSubmit={handleSubmit}
          className="rounded-xl border border-emerald-100 bg-emerald-50/50 p-4"
        >
          <h3 className="text-sm font-semibold text-slate-800">
            {editingId ? 'Edit Meter Reading' : 'Submit Monthly Meter Reading'}
          </h3>
          {apartments.length === 0 ? (
            <p className="mt-2 text-sm text-amber-700">
              No apartments are currently assigned to your account.
            </p>
          ) : (
            <div className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
              <div>
                <label className="block text-xs font-medium text-slate-700">Apartment</label>
                <select
                  required
                  value={apartmentId}
                  onChange={(e) => setApartmentId(e.target.value)}
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
                >
                  <option value="" disabled>
                    Select apartment
                  </option>
                  {apartments.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.entranceName} · Ap. {a.apartmentNumber}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700">Cold Water (m³)</label>
                <input
                  type="number"
                  required
                  step="0.01"
                  min="0"
                  value={coldWaterIndex}
                  onChange={(e) => setColdWaterIndex(e.target.value)}
                  placeholder="0.00"
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700">Hot Water (m³)</label>
                <input
                  type="number"
                  required
                  step="0.01"
                  min="0"
                  value={hotWaterIndex}
                  onChange={(e) => setHotWaterIndex(e.target.value)}
                  placeholder="0.00"
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700">Reading Date</label>
                <input
                  type="date"
                  required
                  value={submittedOn}
                  onChange={(e) => setSubmittedOn(e.target.value)}
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
                />
              </div>
            </div>
          )}

          <div className="mt-4 flex justify-end gap-2">
            <button
              type="button"
              onClick={resetForm}
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            {apartments.length > 0 && (
              <button
                type="submit"
                disabled={submitting}
                className="rounded-lg bg-emerald-600 px-4 py-1.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
              >
                {submitting ? 'Saving…' : editingId ? 'Save Changes' : 'Submit Reading'}
              </button>
            )}
          </div>
        </form>
      )}

      <div className="overflow-x-auto rounded-xl border border-slate-200">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-3">Date</th>
              <th className="px-4 py-3">Apartment</th>
              {isAdmin && <th className="px-4 py-3">Tenant</th>}
              <th className="px-4 py-3">Cold Water</th>
              <th className="px-4 py-3">Hot Water</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">
            {logs.length === 0 ? (
              <tr>
                <td colSpan={isAdmin ? 6 : 5} className="px-4 py-8 text-center text-slate-500">
                  {hasFilters
                    ? 'No meter readings match the selected filters.'
                    : 'No meter readings submitted yet.'}
                </td>
              </tr>
            ) : (
              logs.map((log) => (
                <tr key={log.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-medium text-slate-900">{log.submittedOn}</td>
                  <td className="px-4 py-3 text-slate-700">
                    {log.entranceName} · Ap. {log.apartmentNumber}
                  </td>
                  {isAdmin && (
                    <td className="px-4 py-3 text-slate-600">
                      {log.tenantEmail ?? <span className="text-slate-400">Unassigned</span>}
                    </td>
                  )}
                  <td className="px-4 py-3 font-mono text-slate-700">{log.coldWaterIndex.toFixed(2)} m³</td>
                  <td className="px-4 py-3 font-mono text-slate-700">{log.hotWaterIndex.toFixed(2)} m³</td>
                  <td className="px-4 py-3 text-right">
                    {confirmDeleteId === log.id ? (
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          disabled={deletingId === log.id}
                          onClick={() => handleDelete(log.id)}
                          className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                        >
                          {deletingId === log.id ? 'Deleting…' : 'Confirm'}
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(null)}
                          className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-600 hover:bg-slate-50"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <div className="inline-flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => openEdit(log)}
                          className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(log.id)}
                          className="rounded-md border border-red-200 px-2.5 py-1 text-xs font-medium text-red-600 hover:bg-red-50"
                        >
                          Delete
                        </button>
                      </div>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
