import { ReactNode, useEffect, useState } from 'react';
import { BillDto, IndexLogDto, downloadBill, extractApiError, listBills, listIndexLogs } from '../../api/utilities';

type Load<T> = { kind: 'loading' } | { kind: 'ok'; items: T[] } | { kind: 'failed'; message: string };

function useApartmentList<T>(apartmentId: string, fetch: (apartmentId: string) => Promise<T[]>): Load<T> {
  const [state, setState] = useState<Load<T>>({ kind: 'loading' });

  useEffect(() => {
    let active = true;
    setState({ kind: 'loading' });
    fetch(apartmentId)
      .then((items) => active && setState({ kind: 'ok', items }))
      .catch((err) => active && setState({ kind: 'failed', message: extractApiError(err).message }));
    return () => {
      active = false;
    };
  }, [apartmentId, fetch]);

  return state;
}

const fetchIndexLogs = async (apartmentId: string) =>
  (await listIndexLogs({ apartmentId })).sort((a, b) => b.dataTransmisiei.localeCompare(a.dataTransmisiei));

const fetchBills = async (apartmentId: string) =>
  (await listBills({ apartmentId })).sort((a, b) => b.lunaFacturare.localeCompare(a.lunaFacturare));

function Panel<T>({
  title,
  description,
  state,
  columns,
  emptyText,
  renderRow,
}: {
  title: string;
  description: string;
  state: Load<T>;
  columns: { label: string; align?: 'right' }[];
  emptyText: string;
  renderRow: (item: T) => ReactNode;
}) {
  let body: ReactNode;
  if (state.kind === 'loading') {
    body = <Message text="Loading…" span={columns.length} />;
  } else if (state.kind === 'failed') {
    body = <Message text={state.message} span={columns.length} error />;
  } else if (state.items.length === 0) {
    body = <Message text={emptyText} span={columns.length} />;
  } else {
    body = state.items.map(renderRow);
  }

  return (
    <section className="rounded-2xl bg-white p-6 shadow-xl">
      <div className="mb-4 border-b border-slate-200 pb-4">
        <h2 className="text-lg font-semibold text-slate-900">
          {title}
          {state.kind === 'ok' && ` (${state.items.length})`}
        </h2>
        <p className="text-sm text-slate-600">{description}</p>
      </div>
      <div className="overflow-x-auto rounded-xl border border-slate-200">
        <table className="min-w-full divide-y divide-slate-200 text-left text-sm">
          <thead className="bg-slate-50 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <tr>
              {columns.map((column) => (
                <th key={column.label} className={`px-4 py-3 ${column.align === 'right' ? 'text-right' : ''}`}>
                  {column.label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100 bg-white">{body}</tbody>
        </table>
      </div>
    </section>
  );
}

function Message({ text, span, error }: { text: string; span: number; error?: boolean }) {
  return (
    <tr>
      <td colSpan={span} className={`px-4 py-8 text-center ${error ? 'text-red-600' : 'text-slate-500'}`}>
        {text}
      </td>
    </tr>
  );
}

export default function ApartmentUtilities({ apartmentId }: { apartmentId: string }) {
  const indexLogs = useApartmentList(apartmentId, fetchIndexLogs);
  const bills = useApartmentList(apartmentId, fetchBills);
  const [downloadingId, setDownloadingId] = useState<string | null>(null);
  const [downloadError, setDownloadError] = useState<string | null>(null);

  const handleDownload = async (bill: BillDto) => {
    setDownloadingId(bill.id);
    setDownloadError(null);
    try {
      await downloadBill(bill.id, `bill-${bill.numarApartament}-${bill.month}.txt`);
    } catch (err) {
      setDownloadError(extractApiError(err).message);
    } finally {
      setDownloadingId(null);
    }
  };

  return (
    <>
      <Panel<IndexLogDto>
        title="Index Logs"
        description="Water meter readings submitted for this apartment."
        state={indexLogs}
        columns={[{ label: 'Date' }, { label: 'Cold Water' }, { label: 'Hot Water' }]}
        emptyText="No readings submitted yet."
        renderRow={(log) => (
          <tr key={log.id} className="hover:bg-slate-50/70">
            <td className="px-4 py-3 font-medium text-slate-900">{log.dataTransmisiei}</td>
            <td className="px-4 py-3 font-mono text-slate-700">{log.indexApaRece.toFixed(2)} m³</td>
            <td className="px-4 py-3 font-mono text-slate-700">{log.indexApaCalda.toFixed(2)} m³</td>
          </tr>
        )}
      />

      {downloadError && <p className="text-sm text-red-600">{downloadError}</p>}

      <Panel<BillDto>
        title="Bills"
        description="Bills calculated for this apartment."
        state={bills}
        columns={[{ label: 'Month' }, { label: 'Total' }, { label: 'Status' }, { label: 'Actions', align: 'right' }]}
        emptyText="No bills calculated yet."
        renderRow={(bill) => (
          <tr key={bill.id} className="hover:bg-slate-50/70">
            <td className="px-4 py-3 font-medium text-slate-900">{bill.month}</td>
            <td className="px-4 py-3 font-mono text-slate-700">{bill.valoareTotala.toFixed(2)} RON</td>
            <td className="px-4 py-3">
              {bill.statusTrimisa ? (
                <span className="inline-block rounded-full bg-emerald-100 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                  Published
                </span>
              ) : (
                <span className="inline-block rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-semibold text-amber-700">
                  Draft
                </span>
              )}
            </td>
            <td className="px-4 py-3 text-right">
              <button
                type="button"
                disabled={downloadingId === bill.id}
                onClick={() => handleDownload(bill)}
                className="rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60"
              >
                {downloadingId === bill.id ? 'Downloading…' : 'Download'}
              </button>
            </td>
          </tr>
        )}
      />
    </>
  );
}
