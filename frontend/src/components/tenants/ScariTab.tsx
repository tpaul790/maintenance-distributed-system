import { FormEvent, useState } from 'react';
import {
  ScaraResponse,
  createScara,
  deleteScara,
  updateScara,
} from '../../api/tenants';

interface ScariTabProps {
  scari: ScaraResponse[];
  onSelectScaraApartments: (scaraId: string) => void;
  onMutated: (message: string) => Promise<void>;
  onError: (err: unknown) => void;
}

export default function ScariTab({
  scari,
  onSelectScaraApartments,
  onMutated,
  onError,
}: ScariTabProps) {
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [denumire, setDenumire] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const resetForm = () => {
    setShowForm(false);
    setEditingId(null);
    setDenumire('');
  };

  const openCreate = () => {
    setEditingId(null);
    setDenumire('');
    setShowForm(true);
  };

  const openEdit = (scara: ScaraResponse) => {
    setEditingId(scara.id);
    setDenumire(scara.denumire);
    setShowForm(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const trimmed = denumire.trim();
    setSubmitting(true);
    try {
      if (editingId) {
        await updateScara(editingId, { denumire: trimmed });
        resetForm();
        await onMutated(`Staircase "${trimmed}" updated.`);
      } else {
        await createScara({ denumire: trimmed });
        resetForm();
        await onMutated(`Staircase "${trimmed}" created.`);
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
      await deleteScara(id);
      setConfirmDeleteId(null);
      await onMutated('Staircase deleted.');
    } catch (err) {
      onError(err);
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-3">
        <p className="text-sm text-slate-600">
          Manage building staircases. Click an apartment count to filter the Apartments tab.
        </p>
        <button
          type="button"
          onClick={() => (showForm && !editingId ? resetForm() : openCreate())}
          className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700"
        >
          {showForm && !editingId ? 'Close Form' : '+ Add Staircase'}
        </button>
      </div>

      {showForm && (
        <form
          onSubmit={handleSubmit}
          className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4"
        >
          <h3 className="text-sm font-semibold text-slate-800">
            {editingId ? 'Rename Staircase' : 'Add New Staircase'}
          </h3>
          <div className="mt-3 flex flex-wrap items-end gap-3">
            <div className="min-w-[240px] flex-1">
              <label className="block text-xs font-medium text-slate-700">Staircase Name</label>
              <input
                type="text"
                required
                maxLength={100}
                value={denumire}
                onChange={(e) => setDenumire(e.target.value)}
                placeholder="e.g. Scara C"
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div className="flex gap-2">
              <button
                type="button"
                onClick={resetForm}
                className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={submitting}
                className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
              >
                {submitting ? 'Saving…' : editingId ? 'Save Changes' : 'Create Staircase'}
              </button>
            </div>
          </div>
        </form>
      )}

      <div className="overflow-x-auto rounded-xl border border-slate-200">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Apartments</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">
            {scari.length === 0 ? (
              <tr>
                <td colSpan={3} className="px-4 py-8 text-center text-slate-500">
                  No staircases registered yet.
                </td>
              </tr>
            ) : (
              scari.map((scara) => (
                <tr key={scara.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-medium text-slate-900">{scara.denumire}</td>
                  <td className="px-4 py-3">
                    <button
                      type="button"
                      onClick={() => onSelectScaraApartments(scara.id)}
                      className="inline-flex items-center rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
                    >
                      {scara.apartmentCount} {scara.apartmentCount === 1 ? 'apartment' : 'apartments'}
                    </button>
                  </td>
                  <td className="px-4 py-3 text-right">
                    {confirmDeleteId === scara.id ? (
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          disabled={deletingId === scara.id}
                          onClick={() => handleDelete(scara.id)}
                          className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                        >
                          {deletingId === scara.id ? 'Deleting…' : 'Confirm'}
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
                          onClick={() => openEdit(scara)}
                          className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(scara.id)}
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
