import { NavLink } from 'react-router-dom';

export interface AdminTab {
  label: string;
  to: string;
  end?: boolean;
}

export default function AdminTabs({ items }: { items: AdminTab[] }) {
  return (
    <nav className="flex flex-wrap gap-2 rounded-2xl bg-white p-3 shadow-md">
      {items.map((item) => (
        <NavLink
          key={item.to}
          to={item.to}
          end={item.end}
          className={({ isActive }) =>
            `rounded-lg px-4 py-2 text-sm font-semibold transition ${
              isActive
                ? 'bg-emerald-600 text-white shadow-sm'
                : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
            }`
          }
        >
          {item.label}
        </NavLink>
      ))}
    </nav>
  );
}
