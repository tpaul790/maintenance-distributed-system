import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Person, getCurrentUser } from '../api/users';
import { Session } from '../lib/auth';
import PersonBadge from './PersonBadge';

export default function AccountLink({ session }: { session: Session }) {
  const [person, setPerson] = useState<Person>({ firstName: null, lastName: null, email: session.email, role: session.role });

  useEffect(() => {
    let cancelled = false;
    getCurrentUser()
      .then((user) => {
        if (!cancelled) setPerson(user);
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="mt-2 flex flex-wrap items-center gap-2">
      <Link to="/account" title="My account" className="-ml-1 rounded-lg p-1 pr-3 hover:bg-slate-50">
        <PersonBadge person={person} />
      </Link>
      <span className="inline-block rounded-full bg-indigo-100 px-2.5 py-0.5 text-xs font-semibold text-indigo-700">
        {session.role}
      </span>
    </div>
  );
}
