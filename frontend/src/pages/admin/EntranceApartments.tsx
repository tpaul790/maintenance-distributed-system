import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import axios from 'axios';
import { api } from '../../api/client';

interface Entrance {
  id: string;
  name: string;
}

interface Apartment {
  id: string;
  entranceId: string;
  number: string;
  usableArea: number;
  occupants: number;
  userId: string | null;
}

type State =
  | { kind: 'loading' }
  | { kind: 'ok'; entrance: Entrance | undefined; apartments: Apartment[] }
  | { kind: 'not-found' }
  | { kind: 'error'; message: string };

const areaFormat = new Intl.NumberFormat('ro-RO', { maximumFractionDigits: 2 });

export default function EntranceApartments() {
  const { entranceId } = useParams<{ entranceId: string }>();
  const [state, setState] = useState<State>({ kind: 'loading' });

  useEffect(() => {
    if (!entranceId) return;
    let cancelled = false;
    setState({ kind: 'loading' });
    Promise.all([
      api.get<Apartment[]>('/api/tenants/apartments', { params: { entranceId } }),
      api.get<Entrance[]>('/api/tenants/buildings/entrances'),
    ])
      .then(([apartments, entrances]) => {
        if (cancelled) return;
        setState({
          kind: 'ok',
          entrance: entrances.data.find((e) => e.id === entranceId),
          apartments: apartments.data,
        });
      })
      .catch((err) => {
        if (cancelled) return;
        if (axios.isAxiosError(err) && (err.response?.status === 404 || err.response?.status === 400)) {
          setState({ kind: 'not-found' });
        } else if (axios.isAxiosError(err) && !err.response) {
          setState({ kind: 'error', message: 'Nu se poate contacta API gateway-ul.' });
        } else {
          const message = axios.isAxiosError(err) ? err.response?.data?.message : undefined;
          setState({ kind: 'error', message: message ?? 'Nu s-au putut încărca apartamentele.' });
        }
      });
    return () => {
      cancelled = true;
    };
  }, [entranceId]);

  const title = state.kind === 'ok' && state.entrance ? `Apartamente – ${state.entrance.name}` : 'Apartamente';

  return (
    <div className="w-full max-w-3xl rounded-2xl bg-white p-8 shadow-xl">
      <Link to="/manage/entrances" className="text-sm font-medium text-indigo-600 hover:text-indigo-800">
        ← Înapoi la scări
      </Link>
      <h1 className="mt-2 text-xl font-bold text-slate-900">{title}</h1>

      {state.kind === 'loading' && <p className="mt-4 text-sm text-slate-500">Se încarcă apartamentele…</p>}

      {state.kind === 'not-found' && (
        <p className="mt-4 text-sm text-slate-600">Scara nu există sau nu aparține clădirii pe care o administrați.</p>
      )}

      {state.kind === 'error' && (
        <div role="alert" className="mt-4 rounded-lg border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
          {state.message}
        </div>
      )}

      {state.kind === 'ok' && state.apartments.length === 0 && (
        <p className="mt-4 text-sm text-slate-600">Scara nu are încă niciun apartament.</p>
      )}

      {state.kind === 'ok' && state.apartments.length > 0 && (
        <div className="mt-4 overflow-hidden rounded-lg border border-slate-200">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Nr. apartament</th>
                <th className="px-4 py-3 text-right">Suprafață utilă (m²)</th>
                <th className="px-4 py-3 text-right">Nr. persoane</th>
                <th className="px-4 py-3">Locatar</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200">
              {state.apartments.map((apartment) => (
                <tr key={apartment.id} className="hover:bg-slate-50">
                  <td className="px-4 py-3 font-medium text-slate-900">{apartment.number}</td>
                  <td className="px-4 py-3 text-right tabular-nums text-slate-700">
                    {areaFormat.format(apartment.usableArea)}
                  </td>
                  <td className="px-4 py-3 text-right tabular-nums text-slate-700">{apartment.occupants}</td>
                  <td className="px-4 py-3 text-slate-700">
                    {apartment.userId ? 'Asignat' : <span className="text-slate-400">Neasignat</span>}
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
