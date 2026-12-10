import { useEffect, useRef, useState } from 'react';

interface MonthPickerProps {
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  ariaLabel?: string;
  clearable?: boolean;
  accent?: 'emerald' | 'indigo';
  className?: string;
}

const FULL_MONTHS = [
  'January',
  'February',
  'March',
  'April',
  'May',
  'June',
  'July',
  'August',
  'September',
  'October',
  'November',
  'December',
];

const SHORT_MONTHS = [
  'Jan',
  'Feb',
  'Mar',
  'Apr',
  'May',
  'Jun',
  'Jul',
  'Aug',
  'Sep',
  'Oct',
  'Nov',
  'Dec',
];

const MONTH_RE = /^(\d{4})-(\d{2})$/;

function parseYearMonth(raw: string): { year: number; month: number } | null {
  const match = MONTH_RE.exec(raw.trim());
  if (!match) return null;
  const year = Number(match[1]);
  const month = Number(match[2]);
  if (!Number.isInteger(year) || !Number.isInteger(month) || month < 1 || month > 12) {
    return null;
  }
  return { year, month };
}

function formatYearMonth(year: number, month: number): string {
  return `${year}-${String(month).padStart(2, '0')}`;
}

export default function MonthPicker({
  value,
  onChange,
  placeholder = 'Select month',
  ariaLabel = 'Select month',
  clearable = false,
  accent = 'emerald',
  className = '',
}: MonthPickerProps) {
  const now = new Date();
  const currentYear = now.getFullYear();
  const currentMonth = now.getMonth() + 1;

  const parsed = parseYearMonth(value);
  const [open, setOpen] = useState(false);
  const [viewYear, setViewYear] = useState(parsed?.year ?? currentYear);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;

    const handleMouseDown = (event: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setOpen(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false);
      }
    };

    document.addEventListener('mousedown', handleMouseDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleMouseDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [open]);

  const toggleOpen = () => {
    if (!open) {
      setViewYear(parsed?.year ?? currentYear);
    }
    setOpen((prev) => !prev);
  };

  const selectMonth = (year: number, month: number) => {
    onChange(formatYearMonth(year, month));
    setOpen(false);
  };

  const focusCls =
    accent === 'indigo'
      ? 'focus:border-indigo-500 focus:ring-indigo-200'
      : 'focus:border-emerald-500 focus:ring-emerald-200';
  const selectedCls =
    accent === 'indigo'
      ? 'bg-indigo-600 text-white font-semibold shadow-sm'
      : 'bg-emerald-600 text-white font-semibold shadow-sm';
  const currentOutlineCls =
    accent === 'indigo'
      ? 'border border-indigo-300 bg-indigo-50/60 font-medium text-indigo-700 hover:bg-indigo-100/70'
      : 'border border-emerald-300 bg-emerald-50/60 font-medium text-emerald-700 hover:bg-emerald-100/70';
  const actionLinkCls =
    accent === 'indigo' ? 'text-indigo-600 hover:text-indigo-700' : 'text-emerald-600 hover:text-emerald-700';

  const displayLabel = parsed ? `${FULL_MONTHS[parsed.month - 1]} ${parsed.year}` : placeholder;
  const showClear = clearable && parsed !== null;

  return (
    <div ref={containerRef} className={`relative ${className || 'min-w-[11.5rem]'}`}>
      <button
        type="button"
        aria-label={ariaLabel}
        aria-expanded={open}
        aria-haspopup="dialog"
        onClick={toggleOpen}
        className={`flex w-full items-center justify-between gap-2 rounded-lg border border-slate-300 bg-white px-3 py-2 text-left text-sm shadow-sm transition focus:outline-none focus:ring-2 ${focusCls} ${
          showClear ? 'pr-9' : ''
        }`}
      >
        <span className="flex min-w-0 items-center gap-2">
          <svg
            aria-hidden="true"
            viewBox="0 0 20 20"
            fill="none"
            stroke="currentColor"
            strokeWidth="1.6"
            className="h-4 w-4 shrink-0 text-slate-400"
          >
            <rect x="3" y="4.5" width="14" height="12.5" rx="2" />
            <path d="M6.5 2.5v3M13.5 2.5v3M3 8.5h14" strokeLinecap="round" />
          </svg>
          <span className={`truncate ${parsed ? 'text-slate-700' : 'text-slate-400'}`}>
            {displayLabel}
          </span>
        </span>

        {!showClear && (
          <svg
            aria-hidden="true"
            viewBox="0 0 20 20"
            fill="currentColor"
            className={`h-4 w-4 shrink-0 text-slate-400 transition-transform ${open ? 'rotate-180' : ''}`}
          >
            <path
              fillRule="evenodd"
              d="M5.23 7.21a.75.75 0 011.06.02L10 11.168l3.71-3.938a.75.75 0 111.08 1.04l-4.25 4.5a.75.75 0 01-1.08 0l-4.25-4.5a.75.75 0 01.02-1.06z"
              clipRule="evenodd"
            />
          </svg>
        )}
      </button>

      {showClear && (
        <button
          type="button"
          aria-label="Clear month"
          onClick={() => {
            onChange('');
            setOpen(false);
          }}
          className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
        >
          <svg
            aria-hidden="true"
            viewBox="0 0 20 20"
            fill="currentColor"
            className="h-3.5 w-3.5"
          >
            <path d="M6.28 5.22a.75.75 0 00-1.06 1.06L8.94 10l-3.72 3.72a.75.75 0 101.06 1.06L10 11.06l3.72 3.72a.75.75 0 101.06-1.06L11.06 10l3.72-3.72a.75.75 0 00-1.06-1.06L10 8.94 6.28 5.22z" />
          </svg>
        </button>
      )}

      {open && (
        <div
          role="dialog"
          aria-label={`${ariaLabel} calendar`}
          className="absolute left-0 top-full z-30 mt-1.5 w-64 rounded-xl border border-slate-200 bg-white p-3 shadow-xl"
        >
          <div className="mb-2.5 flex items-center justify-between">
            <button
              type="button"
              aria-label="Previous year"
              onClick={() => setViewYear((y) => y - 1)}
              className="rounded-lg p-1.5 text-slate-600 hover:bg-slate-100 hover:text-slate-900"
            >
              <svg aria-hidden="true" viewBox="0 0 20 20" fill="currentColor" className="h-4 w-4">
                <path
                  fillRule="evenodd"
                  d="M12.79 5.23a.75.75 0 01-.02 1.06L8.832 10l3.938 3.71a.75.75 0 11-1.04 1.08l-4.5-4.25a.75.75 0 010-1.08l4.5-4.25a.75.75 0 011.06.02z"
                  clipRule="evenodd"
                />
              </svg>
            </button>
            <span className="text-sm font-semibold text-slate-800">{viewYear}</span>
            <button
              type="button"
              aria-label="Next year"
              onClick={() => setViewYear((y) => y + 1)}
              className="rounded-lg p-1.5 text-slate-600 hover:bg-slate-100 hover:text-slate-900"
            >
              <svg aria-hidden="true" viewBox="0 0 20 20" fill="currentColor" className="h-4 w-4">
                <path
                  fillRule="evenodd"
                  d="M7.21 14.77a.75.75 0 01.02-1.06L11.168 10 7.23 6.29a.75.75 0 111.04-1.08l4.5 4.25a.75.75 0 010 1.08l-4.5 4.25a.75.75 0 01-1.06-.02z"
                  clipRule="evenodd"
                />
              </svg>
            </button>
          </div>

          <div className="grid grid-cols-3 gap-1.5">
            {SHORT_MONTHS.map((label, idx) => {
              const monthNum = idx + 1;
              const isSelected = parsed?.year === viewYear && parsed?.month === monthNum;
              const isCurrent = currentYear === viewYear && currentMonth === monthNum;
              return (
                <button
                  key={label}
                  type="button"
                  onClick={() => selectMonth(viewYear, monthNum)}
                  className={`rounded-lg px-2 py-2 text-xs transition ${
                    isSelected
                      ? selectedCls
                      : isCurrent
                        ? currentOutlineCls
                        : 'text-slate-700 hover:bg-slate-100'
                  }`}
                >
                  {label}
                </button>
              );
            })}
          </div>

          <div className="mt-3 flex items-center justify-between border-t border-slate-100 pt-2.5">
            <button
              type="button"
              onClick={() => selectMonth(currentYear, currentMonth)}
              className={`text-xs font-semibold ${actionLinkCls}`}
            >
              This month
            </button>
            {clearable && (
              <button
                type="button"
                onClick={() => {
                  onChange('');
                  setOpen(false);
                }}
                className="text-xs font-medium text-slate-500 hover:text-slate-700"
              >
                Clear
              </button>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
