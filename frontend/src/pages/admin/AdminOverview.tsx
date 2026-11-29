import { Outlet } from 'react-router-dom';
import Sidebar, { SidebarItem } from '../../components/Sidebar';

const ITEMS: SidebarItem[] = [
  { label: 'Prezentare generală', to: '/manage', end: true },
  { label: 'Scări de bloc', to: '/manage/entrances' },
  { label: 'Starea sesiunii', to: '/manage/session' },
];

export default function AdminOverview() {
  return (
    <div className="flex min-h-screen bg-gradient-to-br from-slate-100 to-indigo-100">
      <Sidebar items={ITEMS} />
      <main className="flex flex-1 items-start justify-center p-8">
        <Outlet />
      </main>
    </div>
  );
}
