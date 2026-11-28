import { useCallback, useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import {
  ApartmentResponse,
  ScaraResponse,
  TenantHealth,
  TenantResponse,
  extractApiError,
  getTenantHealth,
  listApartments,
  listScari,
  listTenants,
} from '../api/tenants';
import ApartmentsTab from '../components/tenants/ApartmentsTab';
import ScariTab from '../components/tenants/ScariTab';
import TenantsTab from '../components/tenants/TenantsTab';
import { getSession, logout } from '../lib/auth';

type Tab = 'apartments' | 'scari' | 'tenants';

export default function TenantManagementPage() {
  const navigate = useNavigate();
  const session = getSession();
  const isAdmin = session?.role === 'ADMIN';

  const [tab, setTab] = useState<Tab>('apartments');
  const [health, setHealth] = useState<TenantHealth | null>(null);
  const [scari, setScari] = useState<ScaraResponse[]>([]);
  const [apartments, setApartments] = useState<ApartmentResponse[]>([]);
  const [tenants, setTenants] = useState<TenantResponse[]>([]);
  const [scaraFilter, setScaraFilter] = useState('');
  const [userFilter, setUserFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleError = useCallback(
    async (err: unknown) => {
      const { status, message } = extractApiError(err);
      if (status === 401) {
        await logout();
        navigate('/login', { replace: true });
        return;
      }
      setSuccessMsg(null);
      setErrorMsg(message);
    },
    [navigate],
  );

  const loadAll = useCallback(
    async (scaraId: string, userId: string, initial = false) => {
      if (initial) {
        setLoading(true);
      } else {
        setRefreshing(true);
      }
      try {
        const [healthData, scariData, apartmentsData, tenantsData] = await Promise.all([
          getTenantHealth(),
          listScari(),
          listApartments({ scaraId, userId }),
          listTenants(),
        ]);
        setHealth(healthData);
        setScari(scariData);
        setApartments(apartmentsData);
        setTenants(tenantsData);
      } catch (err) {
        await handleError(err);
      } finally {
        setLoading(false);
        setRefreshing(false);
      }
    },
    [handleError],
  );

  useEffect(() => {
    if (!isAdmin) return;
    void loadAll('', '', true);
  }, [isAdmin, loadAll]);

  if (!session) return <Navigate to="/login" replace />;

  const onLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  if (session.role !== 'ADMIN') {
    return (
      <main className="flex min-h-screen items-center justify-center bg-gradient-to-br from-slate-100 to-indigo-100 px-4">
        <div className="w-full max-w-md rounded-2xl bg-white p-8 shadow-xl">
          <span className="inline-block rounded-full bg-amber-100 px-3 py-0.5 text-xs font-semibold text-amber-800">
            403 Forbidden
          </span>
          <h1 className="mt-3 text-xl font-bold text-slate-900">Admin access required</h1>
          <p className="mt-2 text-sm text-slate-600">
            Signed in as <span className="font-semibold">{session.email}</span> ({session.role}).
            Tenant Management endpoints are restricted to administrators.
          </p>
          <div className="mt-6 flex gap-3">
            <button
              type="button"
              onClick={() => navigate('/')}
              className="flex-1 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-700"
            >
              Back to Status
            </button>
            <button
              type="button"
              onClick={onLogout}
              className="rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Logout
            </button>
          </div>
        </div>
      </main>
    );
  }

  const handleFilterChange = async (next: { scaraId: string; userId: string }) => {
    setScaraFilter(next.scaraId);
    setUserFilter(next.userId);
    setErrorMsg(null);
    setRefreshing(true);
    try {
      const data = await listApartments(next);
      setApartments(data);
    } catch (err) {
      await handleError(err);
    } finally {
      setRefreshing(false);
    }
  };

  const handleMutated = async (message: string) => {
    setErrorMsg(null);
    setSuccessMsg(message);
    await loadAll(scaraFilter, userFilter, false);
  };

  const handleSelectScaraApartments = (scaraId: string) => {
    setTab('apartments');
    void handleFilterChange({ scaraId, userId: '' });
  };

  const handleSelectTenantApartments = (userId: string) => {
    setTab('apartments');
    void handleFilterChange({ scaraId: '', userId });
  };

  const totalApartments = scari.reduce((sum, s) => sum + s.apartmentCount, 0);

  const tabButtonCls = (active: boolean) =>
    `rounded-lg px-4 py-2 text-sm font-semibold transition ${
      active
        ? 'bg-indigo-600 text-white shadow-sm'
        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  return (
    <main className="min-h-screen bg-gradient-to-br from-slate-100 to-indigo-100 px-4 py-8">
      <div className="mx-auto max-w-5xl space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-white p-6 shadow-xl">
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-bold text-slate-900">Tenant Management</h1>
              {health?.status === 'UP' && (
                <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                  <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                  Service {health.status}
                </span>
              )}
            </div>
            <p className="mt-1 text-sm text-slate-600">
              Signed in as <span className="font-semibold">{session.email}</span>{' '}
              <span className="ml-1 inline-block rounded-full bg-indigo-100 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">
                {session.role}
              </span>
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              disabled={refreshing || loading}
              onClick={() => {
                setErrorMsg(null);
                setSuccessMsg(null);
                void loadAll(scaraFilter, userFilter, false);
              }}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
            >
              {refreshing ? 'Refreshing…' : 'Refresh'}
            </button>
            <button
              type="button"
              onClick={() => navigate('/')}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Back
            </button>
            <button
              type="button"
              onClick={onLogout}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Logout
            </button>
          </div>
        </header>

        {successMsg && (
          <div
            role="status"
            className="flex items-center justify-between rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800 shadow-sm"
          >
            <span>{successMsg}</span>
            <button
              type="button"
              onClick={() => setSuccessMsg(null)}
              className="ml-4 text-xs font-semibold text-emerald-700 hover:underline"
            >
              Dismiss
            </button>
          </div>
        )}

        {errorMsg && (
          <div
            role="alert"
            className="flex items-center justify-between rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700 shadow-sm"
          >
            <span>{errorMsg}</span>
            <button
              type="button"
              onClick={() => setErrorMsg(null)}
              className="ml-4 text-xs font-semibold text-red-600 hover:underline"
            >
              Dismiss
            </button>
          </div>
        )}

        <section className="grid gap-4 sm:grid-cols-3">
          <div className="rounded-2xl bg-white p-5 shadow-md">
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              Staircases (Scări)
            </p>
            <p className="mt-2 text-3xl font-bold text-slate-900">{scari.length}</p>
          </div>
          <div className="rounded-2xl bg-white p-5 shadow-md">
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              Apartments
            </p>
            <p className="mt-2 text-3xl font-bold text-slate-900">{totalApartments}</p>
          </div>
          <div className="rounded-2xl bg-white p-5 shadow-md">
            <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
              Tenant Accounts
            </p>
            <p className="mt-2 text-3xl font-bold text-slate-900">{tenants.length}</p>
          </div>
        </section>

        <section className="rounded-2xl bg-white p-6 shadow-xl">
          <div className="mb-6 flex flex-wrap gap-2 border-b border-slate-200 pb-4">
            <button
              type="button"
              onClick={() => setTab('apartments')}
              className={tabButtonCls(tab === 'apartments')}
            >
              Apartments ({apartments.length})
            </button>
            <button
              type="button"
              onClick={() => setTab('scari')}
              className={tabButtonCls(tab === 'scari')}
            >
              Scări ({scari.length})
            </button>
            <button
              type="button"
              onClick={() => setTab('tenants')}
              className={tabButtonCls(tab === 'tenants')}
            >
              Tenants ({tenants.length})
            </button>
          </div>

          {loading ? (
            <div className="py-12 text-center text-sm text-slate-500">
              Loading tenant management data…
            </div>
          ) : (
            <>
              {tab === 'apartments' && (
                <ApartmentsTab
                  apartments={apartments}
                  scari={scari}
                  tenants={tenants}
                  scaraFilter={scaraFilter}
                  userFilter={userFilter}
                  onFilterChange={handleFilterChange}
                  onMutated={handleMutated}
                  onError={handleError}
                />
              )}
              {tab === 'scari' && (
                <ScariTab
                  scari={scari}
                  onSelectScaraApartments={handleSelectScaraApartments}
                  onMutated={handleMutated}
                  onError={handleError}
                />
              )}
              {tab === 'tenants' && (
                <TenantsTab
                  tenants={tenants}
                  onSelectTenantApartments={handleSelectTenantApartments}
                  onMutated={handleMutated}
                  onError={handleError}
                />
              )}
            </>
          )}
        </section>
      </div>
    </main>
  );
}
