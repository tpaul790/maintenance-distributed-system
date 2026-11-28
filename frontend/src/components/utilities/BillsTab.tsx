import { FormEvent, useState } from 'react';
import {
  BillResponse,
  UtilityApartmentResponse,
  calculateBills,
  deleteBill,
  downloadBill,
  publishBill,
  publishMonthBills,
} from '../../api/utilities';

interface BillsTabProps {
  isAdmin: boolean;
  bills: BillResponse[];
  apartments: UtilityApartmentResponse[];
  apartmentFilter: string;
  monthFilter: string;
  statusFilter: string;
  onFilterChange: (next: { apartmentId: string; month: string; statusTrimisa: string }) => void;
  onMutated: (message: string) => Promise<void>;
  onError: (err: unknown) => void;
}

function currentMonth(): string {
  return new Date().toISOString().slice(0, 7);
}

export default function BillsTab({
  isAdmin,
  bills,
  apartments,
  apartmentFilter,
  monthFilter,
  statusFilter,
  onFilterChange,
  onMutated,
  onError,
}: BillsTabProps) {
  const [targetMonth, setTargetMonth] = useState(monthFilter || currentMonth());
  const [pretApaRece, setPretApaRece] = useState('12.50');
  const [pretApaCalda, setPretApaCalda] = useState('28.00');
  const [taxaPersoana, setTaxaPersoana] = useState('35.00');
  const [taxaSuprafata, setTaxaSuprafata] = useState('2.50');
  const [calculating, setCalculating] = useState(false);
  const [publishingMonth, setPublishingMonth] = useState(false);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [downloadingId, setDownloadingId] = useState<string | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);

  const handleCalculate = async (e: FormEvent) => {
    e.preventDefault();
    setCalculating(true);
    try {
      const res = await calculateBills({
        month: targetMonth,
        pretApaRece: Number(pretApaRece),
        pretApaCalda: Number(pretApaCalda),
        taxaPersoana: Number(taxaPersoana),
        taxaSuprafata: Number(taxaSuprafata),
        recalculateDrafts: true,
      });
      await onMutated(
        `Calculated ${res.month}: ${res.createdCount} created, ${res.updatedCount} updated, ` +
          `${res.skippedPublishedCount} published skipped (${res.missingIndexApartmentCount} without readings).`,
      );
    } catch (err) {
      onError(err);
    } finally {
      setCalculating(false);
    }
  };

  const handlePublishMonth = async () => {
    setPublishingMonth(true);
    try {
      const res = await publishMonthBills(targetMonth);
      await onMutated(`Published ${res.publishedCount} draft bill(s) for ${res.month}.`);
    } catch (err) {
      onError(err);
    } finally {
      setPublishingMonth(false);
    }
  };

  const handlePublishOne = async (id: string) => {
    setBusyId(id);
    try {
      await publishBill(id);
      await onMutated('Bill published to tenant.');
    } catch (err) {
      onError(err);
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (id: string) => {
    setBusyId(id);
    try {
      await deleteBill(id);
      setConfirmDeleteId(null);
      await onMutated('Draft bill deleted.');
    } catch (err) {
      onError(err);
    } finally {
      setBusyId(null);
    }
  };

  const handleDownload = async (bill: BillResponse) => {
    setDownloadingId(bill.id);
    try {
      const fallback = `factura-${bill.scaraDenumire.replace(/\s+/g, '-')}-Ap${bill.numarApartament}-${bill.month}.txt`;
      await downloadBill(bill.id, fallback);
    } catch (err) {
      onError(err);
    } finally {
      setDownloadingId(null);
    }
  };

  const hasFilters = apartmentFilter !== '' || monthFilter !== '' || statusFilter !== '';

  return (
    <div className="space-y-5">
      {isAdmin && (
        <form
          onSubmit={handleCalculate}
          className="rounded-xl border border-indigo-100 bg-indigo-50/50 p-4"
        >
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h3 className="text-sm font-semibold text-slate-800">
                Monthly Bill Calculation &amp; Publishing
              </h3>
              <p className="text-xs text-slate-600">
                Computes draft bills for all apartments from monthly water deltas, occupants, and surface area.
              </p>
            </div>
          </div>

          <div className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <div>
              <label className="block text-xs font-medium text-slate-700">Billing Month</label>
              <input
                type="month"
                required
                value={targetMonth}
                onChange={(e) => setTargetMonth(e.target.value)}
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Cold Water (RON/m³)</label>
              <input
                type="number"
                required
                step="0.01"
                min="0"
                value={pretApaRece}
                onChange={(e) => setPretApaRece(e.target.value)}
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Hot Water (RON/m³)</label>
              <input
                type="number"
                required
                step="0.01"
                min="0"
                value={pretApaCalda}
                onChange={(e) => setPretApaCalda(e.target.value)}
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Per Person (RON)</label>
              <input
                type="number"
                required
                step="0.01"
                min="0"
                value={taxaPersoana}
                onChange={(e) => setTaxaPersoana(e.target.value)}
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Per m² (RON)</label>
              <input
                type="number"
                required
                step="0.01"
                min="0"
                value={taxaSuprafata}
                onChange={(e) => setTaxaSuprafata(e.target.value)}
                className="mt-1 block w-full rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-200"
              />
            </div>
          </div>

          <div className="mt-4 flex flex-wrap justify-end gap-2">
            <button
              type="submit"
              disabled={calculating || publishingMonth}
              className="rounded-lg bg-indigo-600 px-4 py-1.5 text-sm font-semibold text-white hover:bg-indigo-700 disabled:opacity-60"
            >
              {calculating ? 'Calculating…' : 'Calculate Bills'}
            </button>
            <button
              type="button"
              disabled={calculating || publishingMonth}
              onClick={handlePublishMonth}
              className="rounded-lg bg-emerald-600 px-4 py-1.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
            >
              {publishingMonth ? 'Publishing…' : `Publish Drafts (${targetMonth})`}
            </button>
          </div>
        </form>
      )}

      <div className="flex flex-wrap items-center gap-2">
        <select
          aria-label="Filter bills by apartment"
          value={apartmentFilter}
          onChange={(e) =>
            onFilterChange({ apartmentId: e.target.value, month: monthFilter, statusTrimisa: statusFilter })
          }
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
        >
          <option value="">All accessible apartments</option>
          {apartments.map((a) => (
            <option key={a.id} value={a.id}>
              {a.scaraDenumire} · Ap. {a.numarApartament}
            </option>
          ))}
        </select>

        <input
          aria-label="Filter bills by month"
          type="month"
          value={monthFilter}
          onChange={(e) =>
            onFilterChange({ apartmentId: apartmentFilter, month: e.target.value, statusTrimisa: statusFilter })
          }
          className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
        />

        {isAdmin && (
          <select
            aria-label="Filter bills by status"
            value={statusFilter}
            onChange={(e) =>
              onFilterChange({ apartmentId: apartmentFilter, month: monthFilter, statusTrimisa: e.target.value })
            }
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
          >
            <option value="">All statuses</option>
            <option value="true">Published</option>
            <option value="false">Draft</option>
          </select>
        )}

        {hasFilters && (
          <button
            type="button"
            onClick={() => onFilterChange({ apartmentId: '', month: '', statusTrimisa: '' })}
            className="rounded-lg border border-slate-300 px-3 py-2 text-xs font-medium text-slate-600 hover:bg-slate-50"
          >
            Clear Filters
          </button>
        )}
      </div>

      <div className="overflow-x-auto rounded-xl border border-slate-200">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <tr>
              <th className="px-4 py-3">Month</th>
              <th className="px-4 py-3">Apartment</th>
              <th className="px-4 py-3">Tenant</th>
              <th className="px-4 py-3">Total (RON)</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">
            {bills.length === 0 ? (
              <tr>
                <td colSpan={6} className="px-4 py-8 text-center text-slate-500">
                  {hasFilters
                    ? 'No bills match the selected filters.'
                    : isAdmin
                      ? 'No bills calculated yet. Use the calculator above to generate bills.'
                      : 'No published maintenance bills available yet.'}
                </td>
              </tr>
            ) : (
              bills.map((bill) => (
                <tr key={bill.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-medium text-slate-900">{bill.month}</td>
                  <td className="px-4 py-3 text-slate-700">
                    {bill.scaraDenumire} · Ap. {bill.numarApartament}
                  </td>
                  <td className="px-4 py-3 text-slate-600">
                    {bill.tenantEmail ?? <span className="text-slate-400">Unassigned</span>}
                  </td>
                  <td className="px-4 py-3 font-mono font-semibold text-slate-900">
                    {bill.valoareTotala.toFixed(2)} RON
                  </td>
                  <td className="px-4 py-3">
                    {bill.statusTrimisa ? (
                      <span className="inline-block rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                        Published
                      </span>
                    ) : (
                      <span className="inline-block rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-semibold text-amber-800">
                        Draft
                      </span>
                    )}
                  </td>
                  <td className="px-4 py-3 text-right">
                    <div className="inline-flex flex-wrap items-center justify-end gap-2">
                      <button
                        type="button"
                        disabled={downloadingId === bill.id}
                        onClick={() => handleDownload(bill)}
                        className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
                      >
                        {downloadingId === bill.id ? 'Downloading…' : 'Download'}
                      </button>

                      {isAdmin && !bill.statusTrimisa && (
                        <>
                          <button
                            type="button"
                            disabled={busyId === bill.id}
                            onClick={() => handlePublishOne(bill.id)}
                            className="rounded-md bg-emerald-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
                          >
                            Publish
                          </button>

                          {confirmDeleteId === bill.id ? (
                            <>
                              <button
                                type="button"
                                disabled={busyId === bill.id}
                                onClick={() => handleDelete(bill.id)}
                                className="rounded-md bg-red-600 px-2.5 py-1 text-xs font-semibold text-white hover:bg-red-700 disabled:opacity-60"
                              >
                                Confirm
                              </button>
                              <button
                                type="button"
                                onClick={() => setConfirmDeleteId(null)}
                                className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-600 hover:bg-slate-50"
                              >
                                Cancel
                              </button>
                            </>
                          ) : (
                            <button
                              type="button"
                              onClick={() => setConfirmDeleteId(bill.id)}
                              className="rounded-md border border-red-200 px-2.5 py-1 text-xs font-medium text-red-600 hover:bg-red-50"
                            >
                              Delete
                            </button>
                          )}
                        </>
                      )}
                    </div>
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
