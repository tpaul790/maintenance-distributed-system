import { FormEvent, useState } from 'react';
import {
  ApartmentResponse,
  ScaraResponse,
  TenantResponse,
  assignApartmentTenant,
  createApartment,
  deleteApartment,
  updateApartment,
} from '../../api/tenants';

interface ApartmentsTabProps {
  apartments: ApartmentResponse[];
  scari: ScaraResponse[];
  tenants: TenantResponse[];
  scaraFilter: string;
  userFilter: string;
  onFilterChange: (next: { scaraId: string; userId: string }) => void;
  onMutated: (message: string) => Promise<void>;
  onError: (err: unknown) => void;
}

export default function ApartmentsTab({
  apartments,
  scari,
  tenants,
  scaraFilter,
  userFilter,
  onFilterChange,
  onMutated,
  onError,
}: ApartmentsTabProps) {
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [scaraId, setScaraId] = useState('');
  const [numarApartament, setNumarApartament] = useState('');
  const [suprafataUtila, setSuprafataUtila] = useState('');
  const [numarPersoane, setNumarPersoane] = useState('1');
  const [userId, setUserId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [assigningId, setAssigningId] = useState<string | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const resetForm = () => {
    setShowForm(false);
    setEditingId(null);
    setScaraId('');
    setNumarApartament('');
    setSuprafataUtila('');
    setNumarPersoane('1');
    setUserId('');
  };

  const openCreate = () => {
    setEditingId(null);
    setScaraId(scaraFilter || scari[0]?.id || '');
    setNumarApartament('');
    setSuprafataUtila('');
    setNumarPersoane('1');
    setUserId(userFilter || '');
    setShowForm(true);
  };

  const openEdit = (apt: ApartmentResponse) => {
    setEditingId(apt.id);
    setScaraId(apt.scaraId);
    setNumarApartament(apt.numarApartament);
    setSuprafataUtila(String(apt.suprafataUtila));
    setNumarPersoane(String(apt.numarPersoane));
    setUserId(apt.userId ?? '');
    setShowForm(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const payload = {
      scaraId,
      numarApartament: numarApartament.trim(),
      suprafataUtila: Number(suprafataUtila),
      numarPersoane: Number(numarPersoane),
      userId: userId || null,
    };
    setSubmitting(true);
    try {
      if (editingId) {
        await updateApartment(editingId, payload);
        resetForm();
        await onMutated(`Apartment ${payload.numarApartament} updated.`);
      } else {
        await createApartment(payload);
        resetForm();
        await onMutated(`Apartment ${payload.numarApartament} created.`);
      }
    } catch (err) {
      onError(err);
    } finally {
      setSubmitting(false);
    }
  };

  const handleAssign = async (apartmentId: string, nextUserId: string) => {
    setAssigningId(apartmentId);
    try {
      await assignApartmentTenant(apartmentId, nextUserId || null);
      await onMutated(nextUserId ? 'Tenant assigned to apartment.' : 'Tenant unassigned from apartment.');
    } catch (err) {
      onError(err);
    } finally {
      setAssigningId(null);
    }
  };

  const handleDelete = async (apartmentId: string) => {
    setDeletingId(apartmentId);
    try {
      await deleteApartment(apartmentId);
      setConfirmDeleteId(null);
      await onMutated('Apartment deleted.');
    } catch (err) {
      onError(err);
    } finally {
      setDeletingId(null);
    }
  };

  const hasFilters = scaraFilter !== '' || userFilter !== '';

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-2">
          <select
            aria-label="Filter by staircase"
            value={scaraFilter}
            onChange={(e) => onFilterChange({ scaraId: e.target.value, userId: userFilter })}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
          >
            <option value="">All staircases</option>
            {scari.map((s) => (
              <option key={s.id} value={s.id}>
                {s.denumire}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter by tenant"
            value={userFilter}
            onChange={(e) => onFilterChange({ scaraId: scaraFilter, userId: e.target.value })}
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
          >
            <option value="">All tenants</option>
            {tenants.map((t) => (
              <option key={t.id} value={t.id}>
                {t.email}
              </option>
            ))}
          </select>

          {hasFilters && (
            <button
              type="button"
              onClick={() => onFilterChange({ scaraId: '', userId: '' })}
              className="rounded-lg border border-slate-300 px-3 py-2 text-xs font-medium text-slate-600 hover:bg-slate-50"
            >
              Clear Filters
            </button>
          )}
        </div>

        <button
          type="button"
          onClick={() => (showForm && !editingId ? resetForm() : openCreate())}
          className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700"
        >
          {showForm && !editingId ? 'Close Form' : '+ Add Apartment'}
        </button>
      </div>

      {showForm && (
        <form
          onSubmit={handleSubmit}
          className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4"
        >
          <h3 className="text-sm font-semibold text-slate-800">
            {editingId ? 'Edit Apartment' : 'Add New Apartment'}
          </h3>
          {scari.length === 0 ? (
            <p className="mt-2 text-sm text-amber-700">
              Create at least one staircase in the Scări tab before adding an apartment.
            </p>
          ) : (
            <div className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
              <div>
                <label className="block text-xs font-medium text-slate-700">Staircase</label>
                <select
                  required
                  value={scaraId}
                  onChange={(e) => setScaraId(e.target.value)}
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
                >
                  <option value="" disabled>
                    Select staircase
                  </option>
                  {scari.map((s) => (
                    <option key={s.id} value={s.id}>
                      {s.denumire}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700">Apartment #</label>
                <input
                  type="text"
                  required
                  maxLength={20}
                  value={numarApartament}
                  onChange={(e) => setNumarApartament(e.target.value)}
                  placeholder="e.g. 14"
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700">Area (m²)</label>
                <input
                  type="number"
                  required
                  step="0.1"
                  min="0.1"
                  value={suprafataUtila}
                  onChange={(e) => setSuprafataUtila(e.target.value)}
                  placeholder="52.5"
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700">Occupants</label>
                <input
                  type="number"
                  required
                  step="1"
                  min="0"
                  value={numarPersoane}
                  onChange={(e) => setNumarPersoane(e.target.value)}
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-700">Tenant (optional)</label>
                <select
                  value={userId}
                  onChange={(e) => setUserId(e.target.value)}
                  className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
                >
                  <option value="">Unassigned</option>
                  {tenants.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.email}
                    </option>
                  ))}
                </select>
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
            {scari.length > 0 && (
              <button
                type="submit"
                disabled={submitting}
                className="rounded-lg bg-indigo-600 px-4 py-1.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
              >
                {submitting ? 'Saving…' : editingId ? 'Save Changes' : 'Create Apartment'}
              </button>
            )}
          </div>
        </form>
      )}

      <div className="overflow-x-auto rounded-xl border border-slate-200">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-3">Staircase</th>
              <th className="px-4 py-3">Apt #</th>
              <th className="px-4 py-3">Area</th>
              <th className="px-4 py-3">Occupants</th>
              <th className="px-4 py-3">Assigned Tenant</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">
            {apartments.length === 0 ? (
              <tr>
                <td colSpan={6} className="px-4 py-8 text-center text-slate-500">
                  {hasFilters
                    ? 'No apartments match the selected filters.'
                    : 'No apartments registered yet.'}
                </td>
              </tr>
            ) : (
              apartments.map((apt) => (
                <tr key={apt.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-medium text-slate-900">{apt.scaraDenumire}</td>
                  <td className="px-4 py-3 text-slate-700">Ap. {apt.numarApartament}</td>
                  <td className="px-4 py-3 text-slate-600">{apt.suprafataUtila} m²</td>
                  <td className="px-4 py-3 text-slate-600">{apt.numarPersoane}</td>
                  <td className="px-4 py-3">
                    <select
                      aria-label={`Assign tenant for ${apt.scaraDenumire} apartment ${apt.numarApartament}`}
                      value={apt.userId ?? ''}
                      disabled={assigningId === apt.id}
                      onChange={(e) => handleAssign(apt.id, e.target.value)}
                      className="w-full max-w-[230px] rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-xs text-slate-700 focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200 disabled:opacity-60"
                    >
                      <option value="">Unassigned</option>
                      {tenants.map((t) => (
                        <option key={t.id} value={t.id}>
                          {t.email}
                        </option>
                      ))}
                    </select>
                  </td>
                  <td className="px-4 py-3 text-right">
                    {confirmDeleteId === apt.id ? (
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          disabled={deletingId === apt.id}
                          onClick={() => handleDelete(apt.id)}
                          className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                        >
                          {deletingId === apt.id ? 'Deleting…' : 'Confirm'}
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
                          onClick={() => openEdit(apt)}
                          className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(apt.id)}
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
