import { useCallback, useEffect, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import {
  BillDto,
  IndexLogDto,
  UtilityApartmentDto,
  UtilityHealth,
  extractApiError,
  getUtilityHealth,
  listBills,
  listIndexLogs,
  listUtilityApartments,
} from '../api/utilities';
import Notice from '../components/Notice';
import BillsTab from '../components/utilities/BillsTab';
import IndexLogsTab from '../components/utilities/IndexLogsTab';
import TenantApartmentsCard from '../components/utilities/TenantApartmentsCard';
import { getSession, logout } from '../lib/auth';

type Tab = 'readings' | 'bills';

interface UtilityBillingPageProps {
  embedded?: boolean;
}

export default function UtilityBillingPage({ embedded = false }: UtilityBillingPageProps) {
  const navigate = useNavigate();
  const session = getSession();
  const isAuthenticated = session !== null;
  const isAdmin = session?.role === 'ADMIN';

  const [tab, setTab] = useState<Tab>('readings');
  const [health, setHealth] = useState<UtilityHealth | null>(null);
  const [apartments, setApartments] = useState<UtilityApartmentDto[]>([]);
  const [logs, setLogs] = useState<IndexLogDto[]>([]);
  const [bills, setBills] = useState<BillDto[]>([]);
  const [logAptFilter, setLogAptFilter] = useState('');
  const [logMonthFilter, setLogMonthFilter] = useState('');
  const [billAptFilter, setBillAptFilter] = useState('');
  const [billMonthFilter, setBillMonthFilter] = useState('');
  const [billStatusFilter, setBillStatusFilter] = useState('');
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
    async (
      filters: {
        logApt: string;
        logMonth: string;
        billApt: string;
        billMonth: string;
        billStatus: string;
      },
      initial = false,
    ) => {
      if (initial) {
        setLoading(true);
      } else {
        setRefreshing(true);
      }
      try {
        const [healthData, aptData, logsData, billsData] = await Promise.all([
          getUtilityHealth(),
          listUtilityApartments(),
          listIndexLogs({ apartmentId: filters.logApt, month: filters.logMonth }),
          listBills({
            apartmentId: filters.billApt,
            month: filters.billMonth,
            published: filters.billStatus,
          }),
        ]);
        setHealth(healthData);
        setApartments(aptData);
        setLogs(logsData);
        setBills(billsData);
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
    if (!isAuthenticated) return;
    void loadAll({ logApt: '', logMonth: '', billApt: '', billMonth: '', billStatus: '' }, true);
  }, [isAuthenticated, loadAll]);

  if (!session) return <Navigate to="/login" replace />;

  const handleLogFilterChange = async (next: { apartmentId: string; month: string }) => {
    setLogAptFilter(next.apartmentId);
    setLogMonthFilter(next.month);
    setErrorMsg(null);
    setRefreshing(true);
    try {
      setLogs(await listIndexLogs(next));
    } catch (err) {
      await handleError(err);
    } finally {
      setRefreshing(false);
    }
  };

  const handleBillFilterChange = async (next: {
    apartmentId: string;
    month: string;
    published: string;
  }) => {
    setBillAptFilter(next.apartmentId);
    setBillMonthFilter(next.month);
    setBillStatusFilter(next.published);
    setErrorMsg(null);
    setRefreshing(true);
    try {
      setBills(await listBills(next));
    } catch (err) {
      await handleError(err);
    } finally {
      setRefreshing(false);
    }
  };

  const handleMutated = async (message: string) => {
    setErrorMsg(null);
    setSuccessMsg(message);
    await loadAll(
      {
        logApt: logAptFilter,
        logMonth: logMonthFilter,
        billApt: billAptFilter,
        billMonth: billMonthFilter,
        billStatus: billStatusFilter,
      },
      false,
    );
  };

  const handleRefresh = () => {
    setErrorMsg(null);
    setSuccessMsg(null);
    void loadAll(
      {
        logApt: logAptFilter,
        logMonth: logMonthFilter,
        billApt: billAptFilter,
        billMonth: billMonthFilter,
        billStatus: billStatusFilter,
      },
      false,
    );
  };

  const handleLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  const tabButtonCls = (active: boolean) =>
    `rounded-lg px-4 py-2 text-sm font-semibold transition ${
      active
        ? 'bg-emerald-600 text-white shadow-sm'
        : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
    }`;

  const healthBadge = health?.status === 'UP' && (
    <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
      <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
      Service {health.status}
    </span>
  );

  const refreshButton = (
    <button
      type="button"
      disabled={refreshing || loading}
      onClick={handleRefresh}
      className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
    >
      {refreshing ? 'Refreshing…' : 'Refresh'}
    </button>
  );

  const content = (
    <>
      {successMsg && <Notice kind="success" message={successMsg} onDismiss={() => setSuccessMsg(null)} />}
      {errorMsg && <Notice kind="error" message={errorMsg} onDismiss={() => setErrorMsg(null)} />}

      <section className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-2xl bg-white p-5 shadow-md">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
            {isAdmin ? 'Total Apartments' : 'My Apartments'}
          </p>
          <p className="mt-2 text-3xl font-bold text-slate-900">{apartments.length}</p>
        </div>
        <div className="rounded-2xl bg-white p-5 shadow-md">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
            Meter Readings
          </p>
          <p className="mt-2 text-3xl font-bold text-slate-900">{logs.length}</p>
        </div>
        <div className="rounded-2xl bg-white p-5 shadow-md">
          <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
            {isAdmin ? 'Bills' : 'Published Bills'}
          </p>
          <p className="mt-2 text-3xl font-bold text-slate-900">{bills.length}</p>
        </div>
      </section>

      {!isAdmin && !loading && <TenantApartmentsCard apartments={apartments} />}

      <section className="rounded-2xl bg-white p-6 shadow-xl">
        {embedded && (
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2.5">
              <h2 className="text-lg font-semibold text-slate-900">Utilities &amp; Billing</h2>
              {healthBadge}
            </div>
            {refreshButton}
          </div>
        )}

        <div className="mb-6 flex flex-wrap gap-2 border-b border-slate-200 pb-4">
          <button
            type="button"
            onClick={() => setTab('readings')}
            className={tabButtonCls(tab === 'readings')}
          >
            Meter Readings ({logs.length})
          </button>
          <button
            type="button"
            onClick={() => setTab('bills')}
            className={tabButtonCls(tab === 'bills')}
          >
            Bills ({bills.length})
          </button>
        </div>

        {loading ? (
          <div className="py-12 text-center text-sm text-slate-500">
            Loading utilities and billing data…
          </div>
        ) : (
          <>
            {tab === 'readings' && (
              <IndexLogsTab
                isAdmin={isAdmin}
                logs={logs}
                apartments={apartments}
                apartmentFilter={logAptFilter}
                monthFilter={logMonthFilter}
                onFilterChange={handleLogFilterChange}
                onMutated={handleMutated}
                onError={handleError}
              />
            )}
            {tab === 'bills' && (
              <BillsTab
                isAdmin={isAdmin}
                bills={bills}
                apartments={apartments}
                apartmentFilter={billAptFilter}
                monthFilter={billMonthFilter}
                statusFilter={billStatusFilter}
                onFilterChange={handleBillFilterChange}
                onMutated={handleMutated}
                onError={handleError}
              />
            )}
          </>
        )}
      </section>
    </>
  );

  if (embedded) return content;

  return (
    <main className="min-h-screen bg-gradient-to-br from-slate-100 to-indigo-100 px-4 py-8">
      <div className="mx-auto max-w-5xl space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-white p-6 shadow-xl">
          <div>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-bold text-slate-900">Utilities &amp; Billing</h1>
              {healthBadge}
            </div>
            <p className="mt-1 text-sm text-slate-600">
              Signed in as <span className="font-semibold">{session.email}</span>{' '}
              <span className="ml-1 inline-block rounded-full bg-indigo-100 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">
                {session.role}
              </span>
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {refreshButton}
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Logout
            </button>
          </div>
        </header>

        {content}
      </div>
    </main>
  );
}
