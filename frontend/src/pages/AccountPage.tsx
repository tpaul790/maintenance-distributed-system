import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { errorMessage, errorStatus } from '../api/buildings';
import { CurrentUser, getCurrentUser, updateCurrentUser, updatePassword } from '../api/users';
import Notice from '../components/Notice';
import PersonBadge from '../components/PersonBadge';
import { logout } from '../lib/auth';

const inputCls =
  'mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200';
const labelCls = 'block text-xs font-medium text-slate-700';
const submitCls =
  'rounded-lg bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60';

export default function AccountPage() {
  const navigate = useNavigate();
  const [user, setUser] = useState<CurrentUser | null>(null);
  const [loading, setLoading] = useState(true);
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [savingProfile, setSavingProfile] = useState(false);
  const [savingPassword, setSavingPassword] = useState(false);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const fail = useCallback(
    async (err: unknown, fallback: string) => {
      if (errorStatus(err) === 401) {
        await logout();
        navigate('/login', { replace: true });
        return;
      }
      setSuccessMsg(null);
      setErrorMsg(errorMessage(err, fallback));
    },
    [navigate],
  );

  const succeed = (message: string) => {
    setErrorMsg(null);
    setSuccessMsg(message);
  };

  useEffect(() => {
    let cancelled = false;
    getCurrentUser()
      .then((current) => {
        if (cancelled) return;
        setUser(current);
        setFirstName(current.firstName ?? '');
        setLastName(current.lastName ?? '');
      })
      .catch((err) => {
        if (!cancelled) void fail(err, 'Could not load your account.');
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [fail]);

  const handleProfile = async (e: FormEvent) => {
    e.preventDefault();
    setSavingProfile(true);
    try {
      const updated = await updateCurrentUser(firstName, lastName);
      setUser(updated);
      setFirstName(updated.firstName ?? '');
      setLastName(updated.lastName ?? '');
      succeed('Profile updated.');
    } catch (err) {
      await fail(err, 'Could not update your profile.');
    } finally {
      setSavingProfile(false);
    }
  };

  const handlePassword = async (e: FormEvent) => {
    e.preventDefault();
    if (newPassword !== confirmPassword) {
      setSuccessMsg(null);
      setErrorMsg('The new passwords do not match.');
      return;
    }
    setSavingPassword(true);
    try {
      await updatePassword(currentPassword, newPassword);
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      succeed('Password changed.');
    } catch (err) {
      await fail(err, 'Could not change your password.');
    } finally {
      setSavingPassword(false);
    }
  };

  return (
    <main className="min-h-screen bg-gradient-to-br from-slate-100 to-indigo-100 px-4 py-8">
      <div className="mx-auto max-w-3xl space-y-6">
        <header className="flex flex-wrap items-center justify-between gap-4 rounded-2xl bg-white p-6 shadow-xl">
          <div>
            <h1 className="text-2xl font-bold text-slate-900">My Account</h1>
            {user && (
              <div className="mt-3">
                <PersonBadge person={user} />
              </div>
            )}
          </div>
          <Link
            to="/"
            className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            ← Back
          </Link>
        </header>

        {successMsg && <Notice kind="success" message={successMsg} onDismiss={() => setSuccessMsg(null)} />}
        {errorMsg && <Notice kind="error" message={errorMsg} onDismiss={() => setErrorMsg(null)} />}

        {loading && <div className="py-12 text-center text-sm text-slate-500">Loading account…</div>}

        {user && (
          <>
            <form onSubmit={handleProfile} className="rounded-2xl bg-white p-6 shadow-xl">
              <h2 className="text-lg font-semibold text-slate-900">Profile</h2>
              <div className="mt-4 grid gap-4 sm:grid-cols-2">
                <div>
                  <label htmlFor="firstName" className={labelCls}>First name</label>
                  <input
                    id="firstName"
                    required
                    maxLength={100}
                    autoComplete="given-name"
                    value={firstName}
                    onChange={(e) => setFirstName(e.target.value)}
                    className={inputCls}
                  />
                </div>
                <div>
                  <label htmlFor="lastName" className={labelCls}>Last name</label>
                  <input
                    id="lastName"
                    required
                    maxLength={100}
                    autoComplete="family-name"
                    value={lastName}
                    onChange={(e) => setLastName(e.target.value)}
                    className={inputCls}
                  />
                </div>
              </div>
              <div className="mt-4 flex justify-end">
                <button type="submit" disabled={savingProfile} className={submitCls}>
                  {savingProfile ? 'Saving…' : 'Save Changes'}
                </button>
              </div>
            </form>

            <form onSubmit={handlePassword} className="rounded-2xl bg-white p-6 shadow-xl">
              <h2 className="text-lg font-semibold text-slate-900">Change Password</h2>
              <div className="mt-4 grid gap-4 sm:grid-cols-3">
                <div>
                  <label htmlFor="currentPassword" className={labelCls}>Current password</label>
                  <input
                    id="currentPassword"
                    type="password"
                    required
                    autoComplete="current-password"
                    value={currentPassword}
                    onChange={(e) => setCurrentPassword(e.target.value)}
                    className={inputCls}
                  />
                </div>
                <div>
                  <label htmlFor="newPassword" className={labelCls}>New password (min. 8 characters)</label>
                  <input
                    id="newPassword"
                    type="password"
                    required
                    minLength={8}
                    maxLength={72}
                    autoComplete="new-password"
                    value={newPassword}
                    onChange={(e) => setNewPassword(e.target.value)}
                    className={inputCls}
                  />
                </div>
                <div>
                  <label htmlFor="confirmPassword" className={labelCls}>Confirm new password</label>
                  <input
                    id="confirmPassword"
                    type="password"
                    required
                    autoComplete="new-password"
                    value={confirmPassword}
                    onChange={(e) => setConfirmPassword(e.target.value)}
                    className={inputCls}
                  />
                </div>
              </div>
              <div className="mt-4 flex justify-end">
                <button type="submit" disabled={savingPassword} className={submitCls}>
                  {savingPassword ? 'Saving…' : 'Change Password'}
                </button>
              </div>
            </form>
          </>
        )}
      </div>
    </main>
  );
}
