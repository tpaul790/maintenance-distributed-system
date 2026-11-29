import { FormEvent, useEffect, useState } from 'react';
import { BuildingOverview, errorMessage, errorStatus, getBuildingOverview, updateBuildingAddress } from '../../api/buildings';
import Notice from '../../components/Notice';

type State = { kind: 'loading' } | { kind: 'ok'; building: BuildingOverview } | { kind: 'empty' } | { kind: 'failed' };

const inputCls =
  'mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200';

export default function Overview() {
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [editing, setEditing] = useState(false);
  const [address, setAddress] = useState('');
  const [saving, setSaving] = useState(false);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    let cancelled = false;
    getBuildingOverview()
      .then((building) => {
        if (!cancelled) setState({ kind: 'ok', building });
      })
      .catch((err) => {
        if (cancelled) return;
        if (errorStatus(err) === 404) {
          setState({ kind: 'empty' });
        } else {
          setState({ kind: 'failed' });
          setErrorMsg(errorMessage(err, 'Could not load the building.'));
        }
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const startEdit = (building: BuildingOverview) => {
    setAddress(building.address);
    setEditing(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setErrorMsg(null);
    try {
      const building = await updateBuildingAddress(address);
      setState({ kind: 'ok', building });
      setEditing(false);
      setSuccessMsg('Building address updated.');
    } catch (err) {
      setSuccessMsg(null);
      setErrorMsg(errorMessage(err, 'Could not update the building.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      {successMsg && <Notice kind="success" message={successMsg} onDismiss={() => setSuccessMsg(null)} />}
      {errorMsg && <Notice kind="error" message={errorMsg} onDismiss={() => setErrorMsg(null)} />}

      <section className="rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4">
          <div>
            <h2 className="text-lg font-semibold text-slate-900">Overview</h2>
            <p className="text-sm text-slate-600">The building you manage.</p>
          </div>
          {state.kind === 'ok' && !editing && (
            <button
              type="button"
              onClick={() => startEdit(state.building)}
              className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700"
            >
              Edit Address
            </button>
          )}
        </div>

        {state.kind === 'loading' && (
          <div className="py-12 text-center text-sm text-slate-500">Loading building…</div>
        )}

        {state.kind === 'empty' && (
          <div className="py-12 text-center text-sm text-slate-500">You are not managing any building yet.</div>
        )}

        {state.kind === 'ok' && editing && (
          <form onSubmit={handleSubmit} className="mb-5 rounded-xl border border-emerald-100 bg-emerald-50/50 p-4">
            <h3 className="text-sm font-semibold text-slate-800">Edit Building Address</h3>
            <div className="mt-3">
              <label className="block text-xs font-medium text-slate-700">Address</label>
              <input
                required
                maxLength={255}
                value={address}
                onChange={(e) => setAddress(e.target.value)}
                className={inputCls}
              />
            </div>
            <div className="mt-4 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditing(false)}
                className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
              >
                Cancel
              </button>
              <button
                type="submit"
                disabled={saving}
                className="rounded-lg bg-emerald-600 px-4 py-1.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
              >
                {saving ? 'Saving…' : 'Save Changes'}
              </button>
            </div>
          </form>
        )}

        {state.kind === 'ok' && (
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="rounded-xl border border-slate-200 p-5">
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Managed Building</p>
              <p className="mt-2 text-xl font-bold text-slate-900">{state.building.address}</p>
            </div>
            <div className="rounded-xl border border-slate-200 p-5">
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Building ID</p>
              <p className="mt-2 break-all font-mono text-sm text-slate-700">{state.building.id}</p>
            </div>
          </div>
        )}
      </section>
    </>
  );
}
