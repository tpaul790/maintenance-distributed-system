import { Navigate, useNavigate } from 'react-router-dom';
import { getSession, logout } from '../lib/auth';

export default function StatusPage() {
  const navigate = useNavigate();
  const session = getSession();

  if (!session) return <Navigate to="/login" replace />;

  const onLogout = async () => {
    await logout();
    navigate('/login', { replace: true });
  };

  return (
    <main className="flex min-h-screen items-center justify-center bg-gradient-to-br from-slate-100 to-indigo-100 px-4">
      <div className="w-full max-w-xl rounded-2xl bg-white p-8 shadow-xl">
        <div className="flex items-start justify-between">
          <div>
            <h1 className="text-xl font-bold text-slate-900">Session status</h1>
            <p className="mt-2 text-sm text-slate-600">
              Logged in as <span className="font-semibold">{session.email}</span>
            </p>
            <span className="mt-2 inline-block rounded-full bg-indigo-100 px-3 py-0.5 text-xs font-semibold text-indigo-700">
              {session.role}
            </span>
          </div>
          <button
            onClick={onLogout}
            className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Logout
          </button>
        </div>

        <div className="mt-6 grid gap-3 sm:grid-cols-2">
          <button
            onClick={() => navigate('/tenants')}
            className="rounded-lg bg-indigo-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-indigo-700"
          >
            {session.role === 'ADMIN' ? 'Open Tenant Management' : 'Tenant Management [Admin Only]'}
          </button>
          <button
            onClick={() => navigate('/utilities')}
            className="rounded-lg bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700"
          >
            Open Utilities &amp; Billing
          </button>
        </div>
      </div>
    </main>
  );
}
