import { Role } from '../lib/auth';
import { api } from './client';

export interface Person {
  firstName: string | null;
  lastName: string | null;
  email?: string;
  role?: Role;
}

export interface CurrentUser extends Person {
  id: string;
  email: string;
  role: Role;
}

export function displayName({ firstName, lastName, role }: Person): string {
  return [firstName, lastName].filter(Boolean).join(' ') || (role === 'ADMIN' ? 'Admin' : 'New tenant');
}

export async function getCurrentUser(): Promise<CurrentUser> {
  return (await api.get<CurrentUser>('/api/auth/me')).data;
}

export async function updateCurrentUser(firstName: string, lastName: string): Promise<CurrentUser> {
  return (await api.put<CurrentUser>('/api/auth/me', { firstName, lastName })).data;
}

export async function updatePassword(currentPassword: string, newPassword: string): Promise<void> {
  await api.put('/api/auth/me/password', { currentPassword, newPassword });
}
