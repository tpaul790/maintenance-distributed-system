import { ReactNode } from 'react';
import { Navigate } from 'react-router-dom';
import { getSession, Role } from '../lib/auth';

export type RequiredRole = 'tenant' | 'admin';

interface RequiredProps {
  auth: boolean;
  role?: RequiredRole;
  children: ReactNode;
}

const ROLE_MAP: Record<RequiredRole, Role> = {
  tenant: 'TENANT',
  admin: 'ADMIN',
};

export default function Required({ auth, role, children }: RequiredProps) {
  if (!auth) return <>{children}</>;

  const session = getSession();
  if (!session) return <Navigate to="/login" replace />;
  if (role && session.role !== ROLE_MAP[role]) return <Navigate to="/" replace />;

  return <>{children}</>;
}
