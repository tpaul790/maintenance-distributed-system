import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ApartmentOverview, errorMessage, errorStatus, getApartmentOverview } from '../../api/buildings';
import Notice from '../../components/Notice';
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

  const backTo =
    state.kind === 'ok' ? `/manage/apartments?entranceId=${state.apartment.entrance.id}` : '/manage/apartments';

  return (
    <>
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
              <p className="mt-1 text-sm text-slate-600">
                {state.apartment.userId ? 'A tenant is assigned to this apartment.' : 'No tenant assigned.'}
              </p>
            </div>
          </div>
        )}
      </section>

      {state.kind === 'ok' && <ApartmentUtilities apartmentId={state.apartment.id} />}
    </>
  );
}
