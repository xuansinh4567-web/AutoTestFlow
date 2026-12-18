import { Link } from 'react-router-dom'
import StatusBadge from './StatusBadge.jsx'
import { fmtDate, fmtMs } from '../api/client.js'

export default function RunsTable({ runs, showCase = true }) {
  if (!runs?.length) return <p className="text-sm text-slate-500">Chưa có lần chạy nào.</p>
  return (
    <div className="overflow-x-auto">
      <table className="min-w-full divide-y divide-slate-200">
        <thead>
          <tr>
            <th className="th">#</th>
            {showCase && <th className="th">Test case</th>}
            <th className="th">Trạng thái</th>
            <th className="th">Steps</th>
            <th className="th">Thời gian</th>
            <th className="th">Bắt đầu</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-slate-100">
          {runs.map((r) => (
            <tr key={r.id} className="hover:bg-slate-50">
              <td className="td">
                <Link className="text-indigo-600 hover:underline" to={`/runs/${r.id}`}>#{r.id}</Link>
              </td>
              {showCase && (
                <td className="td">
                  <Link className="hover:underline" to={`/cases/${r.testCaseId}`}>{r.testCaseName}</Link>
                </td>
              )}
              <td className="td"><StatusBadge status={r.status} /></td>
              <td className="td">{r.passedSteps}/{r.totalSteps}</td>
              <td className="td">{fmtMs(r.durationMs)}</td>
              <td className="td text-slate-500">{fmtDate(r.startedAt ?? r.createdAt)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
