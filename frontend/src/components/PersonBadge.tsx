import { Person, displayName } from '../api/users';

export default function PersonBadge({ person }: { person: Person }) {
  const name = displayName(person);
  const initials =
    [person.firstName, person.lastName].map((part) => (part ? Array.from(part)[0] : '')).join('') || '?';

  return (
    <span className="inline-flex items-center gap-3 text-left">
      <span
        aria-hidden="true"
        className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-indigo-100 text-xs font-bold uppercase text-indigo-700"
      >
        {initials}
      </span>
      <span className="min-w-0">
        <span className="block text-sm font-semibold text-slate-900">{name}</span>
        {person.email && <span className="block text-xs text-slate-500">{person.email}</span>}
      </span>
    </span>
  );
}
