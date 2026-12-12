import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  ApartmentOverview,
  assignTenant,
  errorMessage,
  errorStatus,
  getApartmentOverview,
  removeTenant,
} from '../../api/buildings';
import Notice from '../../components/Notice';
import PersonBadge from '../../components/PersonBadge';
import ApartmentUtilities from '../../components/utilities/ApartmentUtilities';

type State =
  | { kind: 'loading' }
  | { kind: 'ok'; apartment: ApartmentOverview }
  | { kind: 'not-found' }
  | { kind: 'failed' };

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-slate-200 bg-slate-50/60 p-4">
      <dt className="text-xs font-semibold uppercase tracking-wide text-slate-500">{label}</dt>
      <dd className="mt-1 font-mono text-lg font-semibold text-slate-900">{value}</dd>
    </div>
  );
}

export default function ApartmentDetails() {
  const { id } = useParams<{ id: string }>();
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [email, setEmail] = useState('');
  const [busy, setBusy] = useState(false);
  const [confirmRemove, setConfirmRemove] = useState(false);
  const [showAssign, setShowAssign] = useState(false);

  const load = useCallback(async () => {
    if (!id) return;
    try {
      setState({ kind: 'ok', apartment: await getApartmentOverview(id) });
    } catch (err) {
      if (errorStatus(err) === 404) {
        setState({ kind: 'not-found' });
      } else {
        setState({ kind: 'failed' });
        setErrorMsg(errorMessage(err, 'Could not load the apartment.'));
      }
    }
  }, [id]);

  useEffect(() => {
    setState({ kind: 'loading' });
    void load();
  }, [load]);

  const runTenantAction = async (action: () => Promise<unknown>, success: string, fallback: string) => {
    setBusy(true);
    try {
      await action();
      setErrorMsg(null);
      setSuccessMsg(success);
      setEmail('');
      setConfirmRemove(false);
      setShowAssign(false);
      await load();
    } catch (err) {
      setSuccessMsg(null);
      setErrorMsg(errorMessage(err, fallback));
    } finally {
      setBusy(false);
    }
  };

  const handleAssign = (e: FormEvent) => {
    e.preventDefault();
    if (!id) return;
    void runTenantAction(() => assignTenant(id, email), 'Tenant assigned.', 'Could not assign the tenant.');
  };

  const handleRemove = () => {
    if (!id) return;
    void runTenantAction(() => removeTenant(id), 'Tenant removed.', 'Could not remove the tenant.');
  };

  const backTo =
    state.kind === 'ok' ? `/manage/apartments?entranceId=${state.apartment.entrance.id}` : '/manage/apartments';

  return (
    <>
      {successMsg && <Notice kind="success" message={successMsg} onDismiss={() => setSuccessMsg(null)} />}
      {errorMsg && <Notice kind="error" message={errorMsg} onDismiss={() => setErrorMsg(null)} />}

      <section className="rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-6 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-4">
          <div>
            <h2 className="text-lg font-semibold text-slate-900">
              {state.kind === 'ok' ? `Apartment ${state.apartment.number}` : 'Apartment'}
            </h2>
            <p className="text-sm text-slate-600">
              {state.kind === 'ok' ? `Entrance ${state.apartment.entrance.name}` : 'Apartment overview.'}
            </p>
          </div>
          <Link
            to={backTo}
            className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            ← Back to apartments
          </Link>
        </div>

        {state.kind === 'loading' && (
          <div className="py-12 text-center text-sm text-slate-500">Loading apartment…</div>
        )}

        {state.kind === 'not-found' && (
          <div className="py-12 text-center text-sm text-slate-500">
            This apartment does not exist in your building.
          </div>
        )}

        {state.kind === 'ok' && (
          <div className="space-y-6">
            <dl className="grid gap-3 sm:grid-cols-3">
              <Stat label="Number" value={state.apartment.number} />
              <Stat label="Usable Area" value={`${state.apartment.usableArea.toFixed(2)} m²`} />
              <Stat label="Occupants" value={String(state.apartment.occupants)} />
            </dl>

            <div className="rounded-xl border border-slate-200 p-4">
              <h3 className="text-sm font-semibold text-slate-800">Tenant</h3>
              {state.apartment.tenant ? (
                <div className="mt-1 flex flex-wrap items-center justify-between gap-3">
                  <PersonBadge person={state.apartment.tenant} />
                  {confirmRemove ? (
                    <div className="inline-flex items-center gap-1.5">
                      <button
                        type="button"
                        disabled={busy}
                        onClick={handleRemove}
                        className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                      >
                        {busy ? 'Removing…' : 'Confirm'}
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmRemove(false)}
                        className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-600 hover:bg-slate-50"
                      >
                        Cancel
                      </button>
                    </div>
                  ) : (
                    <button
                      type="button"
                      onClick={() => setConfirmRemove(true)}
                      className="rounded-md border border-red-200 px-2.5 py-1 text-xs font-medium text-red-600 hover:bg-red-50"
                    >
                      Remove tenant
                    </button>
                  )}
                </div>
              ) : showAssign ? (
                <form onSubmit={handleAssign} className="mt-2 flex flex-wrap items-end gap-2">
                  <div className="min-w-[16rem] flex-1">
                    <label className="block text-xs font-medium text-slate-700">Tenant email</label>
                    <input
                      type="email"
                      required
                      autoFocus
                      aria-label="Tenant email"
                      maxLength={255}
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      placeholder="tenant@example.com"
                      className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
                    />
                  </div>
                  <button
                    type="submit"
                    disabled={busy}
                    className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700 disabled:opacity-60"
                  >
                    {busy ? 'Assigning…' : 'Assign'}
                  </button>
                  <button
                    type="button"
                    disabled={busy}
                    onClick={() => {
                      setShowAssign(false);
                      setEmail('');
                    }}
                    className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-600 hover:bg-slate-50 disabled:opacity-60"
                  >
                    Cancel
                  </button>
                </form>
              ) : (
                <div className="mt-1 flex flex-wrap items-center justify-between gap-3">
                  <p className="text-sm text-slate-600">No tenant assigned.</p>
                  <button
                    type="button"
                    onClick={() => setShowAssign(true)}
                    className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700"
                  >
                    Assign tenant
                  </button>
                </div>
              )}
            </div>
          </div>
        )}
      </section>

      {state.kind === 'ok' && <ApartmentUtilities apartmentId={state.apartment.id} />}
    </>
  );
}
