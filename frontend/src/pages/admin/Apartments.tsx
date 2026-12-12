import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import {
  Apartment,
  AssignmentStatus,
  Entrance,
  createApartment,
  deleteApartment,
  errorMessage,
  errorStatus,
  listApartments,
  listEntrances,
  updateApartment,
} from '../../api/buildings';
import Notice from '../../components/Notice';
import PersonBadge from '../../components/PersonBadge';

type State =
  | { kind: 'loading' }
  | { kind: 'ok'; entrances: Entrance[]; apartments: Apartment[] }
  | { kind: 'no-entrances' }
  | { kind: 'no-building' }
  | { kind: 'failed' };

const inputCls =
  'mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200';

export default function Apartments() {
  const [searchParams, setSearchParams] = useSearchParams();
  const entranceId = searchParams.get('entranceId');
  const statusParam = searchParams.get('assignmentStatus');
  const assignmentStatus: AssignmentStatus =
    statusParam === 'ASSIGNED' || statusParam === 'UNASSIGNED' ? statusParam : 'ANY';
  const showAssigned = assignmentStatus !== 'UNASSIGNED';
  const showUnassigned = assignmentStatus !== 'ASSIGNED';
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [number, setNumber] = useState('');
  const [usableArea, setUsableArea] = useState('');
  const [occupants, setOccupants] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const entrances = await listEntrances();
      if (entrances.length === 0) {
        setState({ kind: 'no-entrances' });
        return;
      }
      if (!entranceId || !entrances.some((e) => e.id === entranceId)) {
        setSearchParams({ entranceId: entrances[0].id, assignmentStatus }, { replace: true });
        return;
      }
      setState({ kind: 'ok', entrances, apartments: await listApartments(entranceId, assignmentStatus) });
    } catch (err) {
      if (errorStatus(err) === 404) {
        setState({ kind: 'no-building' });
      } else {
        setState({ kind: 'failed' });
        setErrorMsg(errorMessage(err, 'Could not load the apartments.'));
      }
    }
  }, [entranceId, assignmentStatus, setSearchParams]);

  useEffect(() => {
    setState({ kind: 'loading' });
    setShowForm(false);
    setEditingId(null);
    setConfirmDeleteId(null);
    void load();
  }, [load]);

  const changeFilter = (assigned: boolean, unassigned: boolean) => {
    if (!entranceId) return;
    const status: AssignmentStatus = assigned && unassigned ? 'ANY' : assigned ? 'ASSIGNED' : 'UNASSIGNED';
    setSearchParams({ entranceId, assignmentStatus: status });
  };

  const fail = (err: unknown, fallback: string) => {
    setSuccessMsg(null);
    setErrorMsg(errorMessage(err, fallback));
  };

  const succeed = async (message: string) => {
    setErrorMsg(null);
    setSuccessMsg(message);
    await load();
  };

  const resetForm = () => {
    setShowForm(false);
    setEditingId(null);
    setNumber('');
    setUsableArea('');
    setOccupants('');
  };

  const openCreate = () => {
    setEditingId(null);
    setNumber('');
    setUsableArea('');
    setOccupants('');
    setShowForm(true);
  };

  const openEdit = (apartment: Apartment) => {
    setEditingId(apartment.id);
    setNumber(apartment.number);
    setUsableArea(String(apartment.usableArea));
    setOccupants(String(apartment.occupants));
    setShowForm(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!entranceId) return;
    const input = { number, usableArea: Number(usableArea), occupants: Number(occupants) };
    setSubmitting(true);
    try {
      if (editingId) {
        await updateApartment(editingId, input);
        resetForm();
        await succeed('Apartment updated.');
      } else {
        await createApartment(entranceId, input);
        resetForm();
        await succeed('Apartment created.');
      }
    } catch (err) {
      fail(err, 'Could not save the apartment.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: string) => {
    setDeletingId(id);
    try {
      await deleteApartment(id);
      setConfirmDeleteId(null);
      await succeed('Apartment deleted.');
    } catch (err) {
      fail(err, 'Could not delete the apartment.');
    } finally {
      setDeletingId(null);
    }
  };


  return (
    <>
      {successMsg && <Notice kind="success" message={successMsg} onDismiss={() => setSuccessMsg(null)} />}
      {errorMsg && <Notice kind="error" message={errorMsg} onDismiss={() => setErrorMsg(null)} />}

      <section className="rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4">
          <div>
            <h2 className="text-lg font-semibold text-slate-900">
              Apartments{state.kind === 'ok' && ` (${state.apartments.length})`}
            </h2>
            <p className="text-sm text-slate-600">Apartments registered in the selected entrance.</p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {state.kind === 'ok' && (
              <select
                aria-label="Select entrance"
                value={entranceId ?? ''}
                onChange={(e) => setSearchParams({ entranceId: e.target.value, assignmentStatus })}
                className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
              >
                {state.entrances.map((entrance) => (
                  <option key={entrance.id} value={entrance.id}>
                    {entrance.name}
                  </option>
                ))}
              </select>
            )}
            {state.kind === 'ok' && (
              <button
                type="button"
                onClick={() => (showForm && !editingId ? resetForm() : openCreate())}
                className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700"
              >
                {showForm && !editingId ? 'Close Form' : '+ Add Apartment'}
              </button>
            )}
          </div>
        </div>

        {state.kind === 'loading' && (
          <div className="py-12 text-center text-sm text-slate-500">Loading apartments…</div>
        )}

        {state.kind === 'no-building' && (
          <div className="py-12 text-center text-sm text-slate-500">You are not managing any building yet.</div>
        )}

        {state.kind === 'no-entrances' && (
          <div className="py-12 text-center text-sm text-slate-500">
            This building has no entrances yet. Add one in the Entrances tab first.
          </div>
        )}

        {state.kind === 'ok' && (
          <div className="space-y-4">
            <div className="flex flex-wrap gap-4 text-sm text-slate-700">
              <label className="inline-flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={showAssigned}
                  disabled={!showUnassigned}
                  onChange={(e) => changeFilter(e.target.checked, showUnassigned)}
                  className="h-4 w-4 accent-emerald-600"
                />
                Show assigned
              </label>
              <label className="inline-flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={showUnassigned}
                  disabled={!showAssigned}
                  onChange={(e) => changeFilter(showAssigned, e.target.checked)}
                  className="h-4 w-4 accent-emerald-600"
                />
                Show unassigned
              </label>
            </div>

            {showForm && (
              <form onSubmit={handleSubmit} className="rounded-xl border border-emerald-100 bg-emerald-50/50 p-4">
                <h3 className="text-sm font-semibold text-slate-800">
                  {editingId ? 'Edit Apartment' : 'Add Apartment'}
                </h3>
                <div className="mt-3 grid gap-3 sm:grid-cols-3">
                  <div>
                    <label className="block text-xs font-medium text-slate-700">Number (1-3 characters)</label>
                    <input
                      required
                      minLength={1}
                      maxLength={3}
                      value={number}
                      onChange={(e) => setNumber(e.target.value)}
                      placeholder="001"
                      className={inputCls}
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-700">Usable Area (m²)</label>
                    <input
                      type="number"
                      required
                      step="0.01"
                      min="0.01"
                      value={usableArea}
                      onChange={(e) => setUsableArea(e.target.value)}
                      placeholder="0.00"
                      className={inputCls}
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-slate-700">Occupants</label>
                    <input
                      type="number"
                      required
                      step="1"
                      min="0"
                      max="10"
                      value={occupants}
                      onChange={(e) => setOccupants(e.target.value)}
                      placeholder="0"
                      className={inputCls}
                    />
                  </div>
                </div>
                <div className="mt-4 flex justify-end gap-2">
                  <button
                    type="button"
                    onClick={resetForm}
                    className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={submitting}
                    className="rounded-lg bg-emerald-600 px-4 py-1.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
                  >
                    {submitting ? 'Saving…' : editingId ? 'Save Changes' : 'Add Apartment'}
                  </button>
                </div>
              </form>
            )}

            <div className="overflow-x-auto rounded-xl border border-slate-200">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Apartment</th>
                    <th className="px-4 py-3">Usable Area</th>
                    <th className="px-4 py-3">Occupants</th>
                    <th className="px-4 py-3">Tenant</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {state.apartments.length === 0 ? (
                    <tr>
                      <td colSpan={5} className="px-4 py-8 text-center text-slate-500">
                        No apartments matching these criteria were found.
                      </td>
                    </tr>
                  ) : (
                    state.apartments.map((apartment) => (
                      <tr key={apartment.id} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3 font-medium text-slate-900">Ap. {apartment.number}</td>
                        <td className="px-4 py-3 font-mono text-slate-700">{apartment.usableArea.toFixed(2)} m²</td>
                        <td className="px-4 py-3 font-mono text-slate-700">{apartment.occupants}</td>
                        <td className="px-4 py-3">
                          {apartment.tenant ? (
                            <PersonBadge person={apartment.tenant} />
                          ) : (
                            <span className="text-slate-400">Unassigned</span>
                          )}
                        </td>
                        <td className="px-4 py-3 text-right">
                          {confirmDeleteId === apartment.id ? (
                            <div className="inline-flex items-center gap-1.5">
                              <button
                                type="button"
                                disabled={deletingId === apartment.id}
                                onClick={() => handleDelete(apartment.id)}
                                className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                              >
                                {deletingId === apartment.id ? 'Deleting…' : 'Confirm'}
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
                              <Link
                                to={`/manage/apartments/${apartment.id}`}
                                className="rounded-md border border-emerald-200 px-2.5 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-50"
                              >
                                View
                              </Link>
                              <button
                                type="button"
                                onClick={() => openEdit(apartment)}
                                className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                              >
                                Edit
                              </button>
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteId(apartment.id)}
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
        )}
      </section>
    </>
  );
}
