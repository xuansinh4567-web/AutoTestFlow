import { useEffect, useState } from 'react'
import { api } from '../api/client.js'
import RunsTable from '../components/RunsTable.jsx'
import ErrorBox from '../components/ErrorBox.jsx'

function Stat({ label, value, className = '' }) {
  return (
    <div className="card">
      <div className="text-xs font-medium tracking-wide text-slate-500 uppercase">{label}</div>
      <div className={`mt-1 text-2xl font-semibold ${className}`}>{value}</div>
    </div>
  )
}

export default function DashboardPage() {
  const [stats, setStats] = useState(null)
  const [runs, setRuns] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    let alive = true
    const load = () =>
      Promise.all([api.stats(), api.recentRuns(15)])
        .then(([s, r]) => {
          if (!alive) return
          setStats(s)
          setRuns(r)
          setError(null)
        })
        .catch((e) => alive && setError(e.message))
    load()
    const t = setInterval(load, 5000)
    return () => {
      alive = false
      clearInterval(t)
    }
  }, [])

  const finished = stats ? stats.passed + stats.failed + stats.error : 0

  return (
    <div className="space-y-6">
      <h1 className="text-xl font-semibold">Dashboard</h1>
      <ErrorBox error={error} />
      {stats && (
        <div className="grid grid-cols-2 gap-4 md:grid-cols-5">
          <Stat label="Tổng run" value={stats.totalRuns} />
          <Stat label="Passed" value={stats.passed} className="text-green-600" />
          <Stat label="Failed" value={stats.failed} className="text-red-600" />
          <Stat label="Error" value={stats.error} className="text-amber-600" />
          <Stat label="Pass rate" value={`${stats.passRate}%`} className="text-indigo-600" />
        </div>
      )}
      {finished > 0 && (
        <div className="flex h-2 overflow-hidden rounded-full bg-slate-200">
          <div className="bg-green-500" style={{ flex: stats.passed }} />
          <div className="bg-red-500" style={{ flex: stats.failed }} />
          <div className="bg-amber-400" style={{ flex: stats.error }} />
        </div>
      )}
      <div className="card">
        <h2 className="mb-3 font-semibold">Run gần đây</h2>
        <RunsTable runs={runs} />
      </div>
    </div>
  )
}
