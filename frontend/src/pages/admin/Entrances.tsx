import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import axios from 'axios';
import { api } from '../../api/client';

interface Entrance {
  id: string;
  name: string;
}

type State =
  | { kind: 'loading' }
  | { kind: 'ok'; entrances: Entrance[] }
  | { kind: 'no-building' }
  | { kind: 'error'; message: string };

export default function Entrances() {
  const [state, setState] = useState<State>({ kind: 'loading' });

  useEffect(() => {
    let cancelled = false;
    api
      .get<Entrance[]>('/api/tenants/buildings/entrances')
      .then(({ data }) => {
        if (!cancelled) setState({ kind: 'ok', entrances: data });
      })
      .catch((err) => {
        if (cancelled) return;
        if (axios.isAxiosError(err) && err.response?.status === 404) {
          setState({ kind: 'no-building' });
        } else if (axios.isAxiosError(err) && !err.response) {
          setState({ kind: 'error', message: 'Nu se poate contacta API gateway-ul.' });
        } else {
          const message = axios.isAxiosError(err) ? err.response?.data?.message : undefined;
          setState({ kind: 'error', message: message ?? 'Nu s-au putut încărca scările.' });
        }
      });
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="w-full max-w-3xl rounded-2xl bg-white p-8 shadow-xl">
      <h1 className="text-xl font-bold text-slate-900">Scări de bloc</h1>

      {state.kind === 'loading' && <p className="mt-4 text-sm text-slate-500">Se încarcă scările…</p>}

      {state.kind === 'no-building' && (
        <p className="mt-4 text-sm text-slate-600">Nu administrați încă nicio clădire.</p>
      )}

      {state.kind === 'error' && (
        <div role="alert" className="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
          {state.message}
        </div>
      )}

      {state.kind === 'ok' && state.entrances.length === 0 && (
        <p className="mt-4 text-sm text-slate-600">Clădirea nu are încă nicio scară.</p>
      )}

      {state.kind === 'ok' && state.entrances.length > 0 && (
        <div className="mt-4 overflow-hidden rounded-lg border border-slate-200">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Denumire</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200">
              {state.entrances.map((entrance) => (
                <tr key={entrance.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-medium text-slate-900">
                    <Link
                      to={`/manage/entrances/${entrance.id}`}
                      className="flex items-center justify-between text-slate-900 hover:text-indigo-700"
                    >
                      {entrance.name}
                      <span className="text-xs font-normal text-indigo-600">Vezi apartamentele →</span>
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
