import { FormEvent, useState } from 'react';
import {
  TenantResponse,
  createTenant,
  deleteTenant,
  updateTenant,
} from '../../api/tenants';

interface TenantsTabProps {
  tenants: TenantResponse[];
  onSelectTenantApartments: (userId: string) => void;
  onMutated: (message: string) => Promise<void>;
  onError: (err: unknown) => void;
}

export default function TenantsTab({
  tenants,
  onSelectTenantApartments,
  onMutated,
  onError,
}: TenantsTabProps) {
  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [deletingId, setDeletingId] = useState<string | null>(null);

  const resetForm = () => {
    setShowForm(false);
    setEditingId(null);
    setEmail('');
    setPassword('');
  };

  const openCreate = () => {
    setEditingId(null);
    setEmail('');
    setPassword('');
    setShowForm(true);
  };

  const openEdit = (tenant: TenantResponse) => {
    setEditingId(tenant.id);
    setEmail(tenant.email);
    setPassword('');
    setShowForm(true);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    const trimmedEmail = email.trim();
    setSubmitting(true);
    try {
      if (editingId) {
        await updateTenant(editingId, {
          email: trimmedEmail,
          password: password === '' ? null : password,
        });
        resetForm();
        await onMutated(`Tenant "${trimmedEmail}" updated.`);
      } else {
        await createTenant({ email: trimmedEmail, password });
        resetForm();
        await onMutated(`Tenant "${trimmedEmail}" created.`);
      }
    } catch (err) {
      onError(err);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async (id: string) => {
    setDeletingId(id);
    try {
      await deleteTenant(id);
      setConfirmDeleteId(null);
      await onMutated('Tenant deleted.');
    } catch (err) {
      onError(err);
    } finally {
      setDeletingId(null);
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between gap-3">
        <p className="text-sm text-slate-600">
          Manage tenant accounts. New tenants can log in immediately using their email and password.
        </p>
        <button
          type="button"
          onClick={() => (showForm && !editingId ? resetForm() : openCreate())}
          className="rounded-lg bg-indigo-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-indigo-700"
        >
          {showForm && !editingId ? 'Close Form' : '+ Add Tenant'}
        </button>
      </div>

      {showForm && (
        <form
          onSubmit={handleSubmit}
          className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4"
        >
          <h3 className="text-sm font-semibold text-slate-800">
            {editingId ? 'Edit Tenant Account' : 'Create Tenant Account'}
          </h3>
          <div className="mt-3 grid gap-3 sm:grid-cols-2">
            <div>
              <label className="block text-xs font-medium text-slate-700">Email</label>
              <input
                type="email"
                required
                maxLength={255}
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="locatar@asociatie.ro"
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>

            <div>
              <label className="block text-xs font-medium text-slate-700">
                Password {editingId ? '(optional)' : '(min. 6 characters)'}
              </label>
              <input
                type="password"
                required={!editingId}
                minLength={editingId && password === '' ? undefined : 6}
                maxLength={100}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder={editingId ? 'Leave blank to keep current password' : 'Enter password'}
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          <div className="mt-4 flex justify-end gap-2">
            <button
              type="button"
              onClick={resetForm}
              className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-lg bg-indigo-600 px-4 py-1.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
            >
              {submitting ? 'Saving…' : editingId ? 'Save Changes' : 'Create Tenant'}
            </button>
          </div>
        </form>
      )}

      <div className="overflow-x-auto rounded-xl border border-slate-200">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">Role</th>
              <th className="px-4 py-3">Assigned Apartments</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">
            {tenants.length === 0 ? (
              <tr>
                <td colSpan={4} className="px-4 py-8 text-center text-slate-500">
                  No tenant accounts registered yet.
                </td>
              </tr>
            ) : (
              tenants.map((tenant) => (
                <tr key={tenant.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-medium text-slate-900">{tenant.email}</td>
                  <td className="px-4 py-3">
                    <span className="inline-block rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700">
                      {tenant.role}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    {tenant.apartments.length === 0 ? (
                      <span className="text-xs text-slate-400">Unassigned</span>
                    ) : (
                      <div className="flex flex-wrap gap-1.5">
                        {tenant.apartments.map((apt) => (
                          <button
                            key={apt.id}
                            type="button"
                            onClick={() => onSelectTenantApartments(tenant.id)}
                            className="inline-flex items-center rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
                          >
                            {apt.scaraDenumire} · Ap. {apt.numarApartament}
                          </button>
                        ))}
                      </div>
                    )}
                  </td>
                  <td className="px-4 py-3 text-right">
                    {confirmDeleteId === tenant.id ? (
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          type="button"
                          disabled={deletingId === tenant.id}
                          onClick={() => handleDelete(tenant.id)}
                          className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                        >
                          {deletingId === tenant.id ? 'Deleting…' : 'Confirm'}
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(null)}
                          className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-600 hover:bg-slate-50"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <div className="inline-flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => openEdit(tenant)}
                          className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                        >
                          Edit
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(tenant.id)}
                          className="rounded-md border border-red-200 px-2.5 py-1 text-xs font-medium text-red-600 hover:bg-red-50"
                        >
                          Delete
                        </button>
                      </div>
                    )}
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
