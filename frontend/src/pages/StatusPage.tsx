import SessionStatus from '../components/SessionStatus';

export default function StatusPage() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-gradient-to-br from-slate-100 to-indigo-100 px-4">
      <SessionStatus />
    </main>
  );
}
