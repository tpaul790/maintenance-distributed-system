import { FormEvent, useState } from 'react';
import {
  BillDto,
  UtilityApartmentDto,
  calculateBills,
  deleteBill,
  downloadBill,
  publishBill,
  publishMonthBills,
} from '../../api/utilities';
import MonthPicker from '../MonthPicker';

interface BillsTabProps {
  isAdmin: boolean;
  bills: BillDto[];
  apartments: UtilityApartmentDto[];
  apartmentFilter: string;
  monthFilter: string;
  statusFilter: string;
  onFilterChange: (next: { apartmentId: string; month: string; published: string }) => void;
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
  const [coldWaterPrice, setColdWaterPrice] = useState('12.50');
  const [hotWaterPrice, setHotWaterPrice] = useState('28.00');
  const [personFee, setPersonFee] = useState('35.00');
  const [areaFee, setAreaFee] = useState('2.50');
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
        coldWaterPrice: Number(coldWaterPrice),
        hotWaterPrice: Number(hotWaterPrice),
        personFee: Number(personFee),
        areaFee: Number(areaFee),
        recalculateDrafts: true,
      });
      await onMutated(
        `Calculated ${res.month}: ${res.created} created, ${res.updated} updated, ` +
          `${res.skipped} published skipped (${res.missingReadings} without readings).`,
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
      await onMutated(`Published ${res.published} draft bill(s) for ${res.month}.`);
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

  const handleDownload = async (bill: BillDto) => {
    setDownloadingId(bill.id);
    try {
      const fallback = `bill-${bill.entranceName.replace(/\s+/g, '-')}-Ap${bill.apartmentNumber}-${bill.month}.txt`;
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
          <div>
            <h3 className="text-sm font-semibold text-slate-800">
              Monthly Bill Calculation &amp; Publishing
            </h3>
            <p className="text-xs text-slate-600">
              Computes draft bills for all apartments from monthly water deltas, occupants, and surface area.
            </p>
          </div>

          <div className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <div>
              <label className="block text-xs font-medium text-slate-700">Billing Month</label>
              <MonthPicker
                value={targetMonth}
                onChange={setTargetMonth}
                placeholder="Select month"
                ariaLabel="Billing Month"
                clearable={false}
                accent="indigo"
                className="mt-1 w-full"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Cold Water (RON/m³)</label>
              <input
                type="number"
                required
                step="0.01"
                min="0"
                value={coldWaterPrice}
                onChange={(e) => setColdWaterPrice(e.target.value)}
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
                value={hotWaterPrice}
                onChange={(e) => setHotWaterPrice(e.target.value)}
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
                value={personFee}
                onChange={(e) => setPersonFee(e.target.value)}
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
                value={areaFee}
                onChange={(e) => setAreaFee(e.target.value)}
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
        {(isAdmin || apartments.length > 1) && (
          <select
            aria-label="Filter bills by apartment"
            value={apartmentFilter}
            onChange={(e) =>
              onFilterChange({ apartmentId: e.target.value, month: monthFilter, published: statusFilter })
            }
            className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm text-slate-700 focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-200"
          >
            <option value="">All accessible apartments</option>
            {apartments.map((a) => (
              <option key={a.id} value={a.id}>
                {a.entranceName} · Ap. {a.apartmentNumber}
              </option>
            ))}
          </select>
        )}

        <MonthPicker
          value={monthFilter}
          onChange={(month) =>
            onFilterChange({ apartmentId: apartmentFilter, month, published: statusFilter })
          }
          placeholder="Filter by month"
          ariaLabel="Filter bills by month"
          clearable
        />

        {isAdmin && (
          <select
            aria-label="Filter bills by status"
            value={statusFilter}
            onChange={(e) =>
              onFilterChange({ apartmentId: apartmentFilter, month: monthFilter, published: e.target.value })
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
            onClick={() => onFilterChange({ apartmentId: '', month: '', published: '' })}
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
              {isAdmin && <th className="px-4 py-3">Tenant</th>}
              <th className="px-4 py-3">Total (RON)</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3 text-right">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">
            {bills.length === 0 ? (
              <tr>
                <td colSpan={isAdmin ? 6 : 5} className="px-4 py-8 text-center text-slate-500">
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
                    {bill.entranceName} · Ap. {bill.apartmentNumber}
                  </td>
                  {isAdmin && (
                    <td className="px-4 py-3 text-slate-600">
                      {bill.tenantEmail ?? <span className="text-slate-400">Unassigned</span>}
                    </td>
                  )}
                  <td className="px-4 py-3 font-mono font-semibold text-slate-900">
                    {bill.totalAmount.toFixed(2)} RON
                  </td>
                  <td className="px-4 py-3">
                    {bill.published ? (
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

                      {isAdmin && !bill.published && (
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
