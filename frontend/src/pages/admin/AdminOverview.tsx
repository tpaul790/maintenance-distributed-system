import { Navigate, Outlet, useNavigate } from 'react-router-dom';
import AdminTabs, { AdminTab } from '../../components/AdminTabs';
import { getSession, logout } from '../../lib/auth';

const ITEMS: AdminTab[] = [
  { label: 'Overview', to: '/manage', end: true },
  { label: 'Entrances', to: '/manage/entrances' },
  { label: 'Apartments', to: '/manage/apartments' },
  { label: 'Utilities & Billing', to: '/manage/utilities' },
  { label: 'Session Status', to: '/manage/session' },
];

export default function AdminOverview() {
  const navigate = useNavigate();
  const session = getSession();

  if (!session) return <Navigate to="/login" replace />;

  const onLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <main className="min-h-screen bg-gradient-to-br from-slate-100 to-indigo-100 px-4 py-8">
      <div className="mx-auto max-w-5xl space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-white p-6 shadow-xl">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">Building Administration</h1>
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
              onClick={onLogout}
              className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Logout
            </button>
          </div>
        </header>

        <AdminTabs items={ITEMS} />

        <Outlet />
      </div>
    </main>
  );
}
