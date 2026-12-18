import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, fmtMs, isActive } from '../api/client.js'
import RunsTable from '../components/RunsTable.jsx'
import ErrorBox from '../components/ErrorBox.jsx'
import DailyTrendChart, { Legend } from '../components/DailyTrendChart.jsx'

const RANGES = [7, 14, 30]

function Stat({ label, value, className = '' }) {
  return (
    <div className="card">
      <div className="text-xs font-medium tracking-wide text-slate-500 uppercase">{label}</div>
      <div className={`mt-1 text-2xl font-semibold ${className}`}>{value}</div>
    </div>
  )
}

export default function DashboardPage() {
  const [days, setDays] = useState(14)
  const [stats, setStats] = useState(null)
  const [daily, setDaily] = useState([])
  const [topFailing, setTopFailing] = useState([])
  const [runs, setRuns] = useState([])
  const [showTable, setShowTable] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    let alive = true
    let timer
    const load = () =>
      Promise.all([api.stats(), api.dailyStats(days), api.topFailing(5), api.recentRuns(15)])
        .then(([s, d, t, r]) => {
          if (!alive) return
          setStats(s)
          setDaily(d)
          setTopFailing(t)
          setRuns(r)
          setError(null)
          // Có run đang chạy → refresh nhanh hơn
          timer = setTimeout(load, r.some((x) => isActive(x.status)) ? 2000 : 10000)
        })
        .catch((e) => {
          if (!alive) return
          setError(e.message)
          timer = setTimeout(load, 5000) // backend chưa lên / mất kết nối → thử lại
        })
    load()
    return () => {
      alive = false
      clearTimeout(timer)
    }
  }, [days])

  return (
    <div className="space-y-6">
      <h1 className="text-xl font-semibold">Dashboard</h1>
      <ErrorBox error={error} />
      {stats && (
        <div className="grid grid-cols-2 gap-4 md:grid-cols-5">
          <Stat label="Tổng run" value={stats.totalRuns} />
          <Stat label="Pass rate" value={`${stats.passRate}%`} />
          <Stat label="Failed" value={stats.failed} />
          <Stat label="Error" value={stats.error} />
          <Stat label="TB thời gian chạy" value={fmtMs(stats.avgDurationMs)} />
        </div>
      )}

      <div className="card">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="font-semibold">Kết quả theo ngày</h2>
            <Legend />
          </div>
          <div className="flex items-center gap-2">
            <div className="flex rounded-md border border-slate-300 p-0.5">
              {RANGES.map((d) => (
                <button key={d} onClick={() => setDays(d)}
                  className={`rounded px-2.5 py-1 text-xs font-medium ${d === days ? 'bg-indigo-600 text-white' : 'text-slate-600 hover:bg-slate-100'}`}>
                  {d} ngày
                </button>
              ))}
            </div>
            <button className="btn-secondary px-2 py-1 text-xs" onClick={() => setShowTable(!showTable)}>
              {showTable ? 'Xem biểu đồ' : 'Xem bảng'}
            </button>
          </div>
        </div>
        {showTable ? (
          <div className="max-h-64 overflow-y-auto">
            <table className="min-w-full divide-y divide-slate-200">
              <thead><tr><th className="th">Ngày</th><th className="th">Passed</th><th className="th">Failed</th><th className="th">Error</th></tr></thead>
              <tbody className="divide-y divide-slate-100">
                {[...daily].reverse().map((d) => (
                  <tr key={d.date}><td className="td">{d.date}</td><td className="td">{d.passed}</td><td className="td">{d.failed}</td><td className="td">{d.error}</td></tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <DailyTrendChart data={daily} />
        )}
      </div>

      <div className="grid gap-6 lg:grid-cols-[2fr_1fr]">
        <div className="card">
          <h2 className="mb-3 font-semibold">Run gần đây</h2>
          <RunsTable runs={runs} />
        </div>
        <div className="card">
          <h2 className="mb-3 font-semibold">Test case hay fail</h2>
          {!topFailing.length && <p className="text-sm text-slate-500">Chưa có test case nào fail.</p>}
          <ul className="space-y-3">
            {topFailing.map((c) => (
              <li key={c.testCaseId}>
                <div className="flex items-baseline justify-between gap-2 text-sm">
                  <Link to={`/cases/${c.testCaseId}`} className="truncate text-indigo-700 hover:underline">{c.testCaseName}</Link>
                  <span className="shrink-0 text-xs text-slate-500">{c.failedRuns}/{c.totalRuns} run · <b className="text-slate-700">{c.failRate}%</b></span>
                </div>
                <div className="mt-1 h-1.5 overflow-hidden rounded-full bg-slate-100">
                  <div className="h-full rounded-full bg-[#dc3c3d]" style={{ width: `${c.failRate}%` }} />
                </div>
              </li>
            ))}
          </ul>
        </div>
      </div>
    </div>
  )
}
