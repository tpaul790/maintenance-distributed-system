import { useEffect, useState } from 'react';
import axios from 'axios';
import { api } from '../../api/client';

interface BuildingOverview {
  id: string;
  address: string;
}

type State =
  | { kind: 'loading' }
  | { kind: 'ok'; building: BuildingOverview }
  | { kind: 'empty' }
  | { kind: 'error'; message: string };

export default function Overview() {
  const [state, setState] = useState<State>({ kind: 'loading' });

  useEffect(() => {
    let cancelled = false;
    api
      .get<BuildingOverview>('/api/tenants/buildings/overview')
      .then(({ data }) => {
        if (!cancelled) setState({ kind: 'ok', building: data });
      })
      .catch((err) => {
        if (cancelled) return;
        if (axios.isAxiosError(err) && err.response?.status === 404) {
          setState({ kind: 'empty' });
        } else if (axios.isAxiosError(err) && !err.response) {
          setState({ kind: 'error', message: 'Nu se poate contacta API gateway-ul.' });
        } else {
          const message = axios.isAxiosError(err) ? err.response?.data?.message : undefined;
          setState({ kind: 'error', message: message ?? 'Nu s-a putut încărca clădirea.' });
        }
      });
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="w-full max-w-xl rounded-2xl bg-white p-8 shadow-xl">
      <h1 className="text-xl font-bold text-slate-900">Prezentare generală</h1>

      {state.kind === 'loading' && <p className="mt-4 text-sm text-slate-500">Se încarcă clădirea…</p>}

      {state.kind === 'empty' && (
        <p className="mt-4 text-sm text-slate-600">Nu administrați încă nicio clădire.</p>
      )}

      {state.kind === 'error' && (
        <div role="alert" className="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
          {state.message}
        </div>
      )}

      {state.kind === 'ok' && (
        <div className="mt-4 rounded-lg border border-slate-200 p-4">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">Clădire administrată</p>
          <p className="mt-1 text-lg font-semibold text-slate-900">{state.building.address}</p>
          <p className="mt-1 text-xs text-slate-500">ID: {state.building.id}</p>
        </div>
      )}
    </div>
  );
}
