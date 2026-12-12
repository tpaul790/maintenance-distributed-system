import { FormEvent, useCallback, useEffect, useState } from 'react';
import {
  Apartment,
  Entrance,
  assignTenant,
  errorMessage,
  errorStatus,
  listApartments,
  listEntrances,
} from '../../api/buildings';
import Notice from '../../components/Notice';

type State =
  | { kind: 'loading' }
  | { kind: 'ok'; entrances: Entrance[] }
  | { kind: 'no-entrances' }
  | { kind: 'no-building' }
  | { kind: 'failed' };

const inputCls =
  'mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200';

export default function Enrollment() {
  const [state, setState] = useState<State>({ kind: 'loading' });
  const [entranceId, setEntranceId] = useState('');
  const [vacant, setVacant] = useState<Apartment[]>([]);
  const [apartmentId, setApartmentId] = useState('');
  const [email, setEmail] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    (async () => {
      try {
        const entrances = await listEntrances();
        if (entrances.length === 0) {
          setState({ kind: 'no-entrances' });
          return;
        }
        setState({ kind: 'ok', entrances });
        setEntranceId(entrances[0].id);
      } catch (err) {
        if (errorStatus(err) === 404) {
          setState({ kind: 'no-building' });
        } else {
          setState({ kind: 'failed' });
          setErrorMsg(errorMessage(err, 'Could not load the entrances.'));
        }
      }
    })();
  }, []);

  const loadVacant = useCallback(async () => {
    if (!entranceId) return;
    try {
      const free = (await listApartments(entranceId)).filter((a) => !a.userId);
      setVacant(free);
      setApartmentId((current) => (free.some((a) => a.id === current) ? current : free[0]?.id ?? ''));
    } catch (err) {
      setErrorMsg(errorMessage(err, 'Could not load the apartments.'));
    }
  }, [entranceId]);

  useEffect(() => {
    void loadVacant();
  }, [loadVacant]);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!apartmentId) return;
    const number = vacant.find((a) => a.id === apartmentId)?.number;
    setSubmitting(true);
    try {
      await assignTenant(apartmentId, email);
      setErrorMsg(null);
      setSuccessMsg(`Tenant assigned to apartment ${number}.`);
      setEmail('');
      await loadVacant();
    } catch (err) {
      setSuccessMsg(null);
      setErrorMsg(errorMessage(err, 'Could not assign the tenant.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <>
      {successMsg && <Notice kind="success" message={successMsg} onDismiss={() => setSuccessMsg(null)} />}
      {errorMsg && <Notice kind="error" message={errorMsg} onDismiss={() => setErrorMsg(null)} />}

      <section className="rounded-2xl bg-white p-6 shadow-xl">
        <div className="mb-6 border-b border-slate-200 pb-4">
          <h2 className="text-lg font-semibold text-slate-900">Tenant Enrollment</h2>
          <p className="text-sm text-slate-600">Enroll a tenant by email and assign them to a vacant apartment.</p>
        </div>

        {state.kind === 'loading' && (
          <div className="py-12 text-center text-sm text-slate-500">Loading…</div>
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
          <form onSubmit={handleSubmit} className="grid gap-4 sm:grid-cols-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Tenant email</label>
              <input
                type="email"
                required
                maxLength={255}
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="tenant@example.com"
                className={inputCls}
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Entrance</label>
              <select value={entranceId} onChange={(e) => setEntranceId(e.target.value)} className={inputCls}>
                {state.entrances.map((entrance) => (
                  <option key={entrance.id} value={entrance.id}>
                    {entrance.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Apartment</label>
              <select
                required
                value={apartmentId}
                onChange={(e) => setApartmentId(e.target.value)}
                disabled={vacant.length === 0}
                className={inputCls}
              >
                {vacant.length === 0 && <option value="">No vacant apartments</option>}
                {vacant.map((apartment) => (
                  <option key={apartment.id} value={apartment.id}>
                    Ap. {apartment.number}
                  </option>
                ))}
              </select>
            </div>
            <div className="flex justify-end sm:col-span-3">
              <button
                type="submit"
                disabled={submitting || !apartmentId}
                className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-emerald-700 disabled:opacity-60"
              >
                {submitting ? 'Assigning…' : 'Assign Tenant'}
              </button>
            </div>
          </form>
        )}
      </section>
    </>
  );
}
