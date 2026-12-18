export default function ErrorBox({ error }) {
  if (!error) return null
  return (
    <div className="mb-4 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">{String(error)}</div>
  )
}
