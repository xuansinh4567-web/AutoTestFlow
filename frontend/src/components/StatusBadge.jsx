const STYLES = {
  PENDING: 'bg-slate-100 text-slate-600',
  RUNNING: 'bg-blue-100 text-blue-700 animate-pulse',
  PASSED: 'bg-green-100 text-green-700',
  FAILED: 'bg-red-100 text-red-700',
  ERROR: 'bg-amber-100 text-amber-800',
  SKIPPED: 'bg-slate-100 text-slate-500',
}

export default function StatusBadge({ status }) {
  return (
    <span className={`inline-block rounded-full px-2 py-0.5 text-xs font-semibold ${STYLES[status] ?? STYLES.PENDING}`}>
      {status}
    </span>
  )
}
