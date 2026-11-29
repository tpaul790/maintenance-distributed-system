interface NoticeProps {
  kind: 'success' | 'error';
  message: string;
  onDismiss: () => void;
}

export default function Notice({ kind, message, onDismiss }: NoticeProps) {
  const success = kind === 'success';
  return (
    <div
      role={success ? 'status' : 'alert'}
      className={`flex items-center justify-between rounded-xl border px-4 py-3 text-sm shadow-sm ${
        success ? 'border-emerald-200 bg-emerald-50 text-emerald-800' : 'border-red-200 bg-red-50 text-red-700'
      }`}
    >
      <span>{message}</span>
      <button
        type="button"
        onClick={onDismiss}
        className={`ml-4 text-xs font-semibold hover:underline ${success ? 'text-emerald-700' : 'text-red-600'}`}
      >
        Dismiss
      </button>
    </div>
  );
}
