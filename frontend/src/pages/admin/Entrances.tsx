import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Entrance,
  createEntrance,
  deleteEntrance,
  errorMessage,
  errorStatus,
  listEntrances,
  renameEntrance,
} from '../../api/buildings';
import Notice from '../../components/Notice';

type State = { kind: 'loading' } | { kind: 'ok'; entrances: Entrance[] } | { kind: 'no-building' } | { kind: 'failed' };

const inputCls =
  'mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200';

export default function Entrances() {
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [name, setName] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      setState({ kind: 'ok', entrances: await listEntrances() });
    } catch (err) {
      if (errorStatus(err) === 404) {
        setState({ kind: 'no-building' });
      } else {
        setState({ kind: 'failed' });
        setErrorMsg(errorMessage(err, 'Could not load the entrances.'));
      }
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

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
    setName('');
  };

  const openCreate = () => {
    setEditingId(null);
    setName('');
    setShowForm(true);
  };

  const openEdit = (entrance: Entrance) => {
    setEditingId(entrance.id);
    setName(entrance.name);
    setShowForm(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      if (editingId) {
        await renameEntrance(editingId, name);
        resetForm();
        await succeed('Entrance updated.');
      } else {
        await createEntrance(name);
        resetForm();
        await succeed('Entrance created.');
      }
    } catch (err) {
      fail(err, 'Could not save the entrance.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: string) => {
    setDeletingId(id);
    try {
      await deleteEntrance(id);
      setConfirmDeleteId(null);
      await succeed('Entrance deleted.');
    } catch (err) {
      fail(err, 'Could not delete the entrance.');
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
              Entrances{state.kind === 'ok' && ` (${state.entrances.length})`}
            </h2>
            <p className="text-sm text-slate-600">Entrances of the building you manage.</p>
          </div>
          {state.kind === 'ok' && (
            <button
              type="button"
              onClick={() => (showForm && !editingId ? resetForm() : openCreate())}
              className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700"
            >
              {showForm && !editingId ? 'Close Form' : '+ Add Entrance'}
            </button>
          )}
        </div>

        {state.kind === 'loading' && (
          <div className="py-12 text-center text-sm text-slate-500">Loading entrances…</div>
        )}

        {state.kind === 'no-building' && (
          <div className="py-12 text-center text-sm text-slate-500">You are not managing any building yet.</div>
        )}

        {state.kind === 'ok' && (
          <div className="space-y-4">
            {showForm && (
              <form onSubmit={handleSubmit} className="rounded-xl border border-emerald-100 bg-emerald-50/50 p-4">
                <h3 className="text-sm font-semibold text-slate-800">
                  {editingId ? 'Edit Entrance' : 'Add Entrance'}
                </h3>
                <div className="mt-3 sm:max-w-sm">
                  <label className="block text-xs font-medium text-slate-700">Name</label>
                  <input
                    required
                    maxLength={100}
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="e.g. Entrance A"
                    className={inputCls}
                  />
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
                    {submitting ? 'Saving…' : editingId ? 'Save Changes' : 'Add Entrance'}
                  </button>
                </div>
              </form>
            )}

            <div className="overflow-x-auto rounded-xl border border-slate-200">
              <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
                <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Name</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 bg-white">
                  {state.entrances.length === 0 ? (
                    <tr>
                      <td colSpan={2} className="px-4 py-8 text-center text-slate-500">
                        This building has no entrances yet.
                      </td>
                    </tr>
                  ) : (
                    state.entrances.map((entrance) => (
                      <tr key={entrance.id} className="hover:bg-slate-50/70">
                        <td className="px-4 py-3 font-medium text-slate-900">{entrance.name}</td>
                        <td className="px-4 py-3 text-right">
                          {confirmDeleteId === entrance.id ? (
                            <div className="inline-flex items-center gap-1.5">
                              <button
                                type="button"
                                disabled={deletingId === entrance.id}
                                onClick={() => handleDelete(entrance.id)}
                                className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                              >
                                {deletingId === entrance.id ? 'Deleting…' : 'Confirm'}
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
                                to={`/manage/apartments?entranceId=${entrance.id}`}
                                className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                              >
                                View Apartments
                              </Link>
                              <button
                                type="button"
                                onClick={() => openEdit(entrance)}
                                className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                              >
                                Edit
                              </button>
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteId(entrance.id)}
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
