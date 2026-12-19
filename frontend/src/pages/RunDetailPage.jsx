import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, fmtDate, fmtMs, isActive } from '../api/client.js'
import StatusBadge from '../components/StatusBadge.jsx'
import ErrorBox from '../components/ErrorBox.jsx'
import Modal from '../components/Modal.jsx'

export default function RunDetailPage() {
  const { runId } = useParams()
  const navigate = useNavigate()
  const [run, setRun] = useState(null)
  const [error, setError] = useState(null)
  const [preview, setPreview] = useState(null)
  const [rerunning, setRerunning] = useState(false)

  // Poll mỗi 2s cho tới khi run kết thúc
  useEffect(() => {
    let alive = true
    let timer
    // Chạy lại → cùng trang, runId mới: không hiện tạm dữ liệu của run cũ
    setRun(null)
    setPreview(null)
    const load = () =>
      api.getRun(runId).then((r) => {
        if (!alive) return
        setRun(r)
        setError(null)
        if (isActive(r.status)) timer = setTimeout(load, 2000)
      }).catch((e) => alive && setError(e.message))
    load()
    return () => {
      alive = false
      clearTimeout(timer)
    }
  }, [runId])

  if (!run) return <ErrorBox error={error} />

  const pct = run.totalSteps ? Math.round((run.logs.length / run.totalSteps) * 100) : 0

  const rerun = async () => {
    setRerunning(true)
    try {
      const next = await api.triggerRun(run.testCaseId)
      navigate(`/runs/${next.id}`)
    } catch (e) {
      setError(e.message)
    } finally {
      setRerunning(false)
    }
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div className="min-w-0">
          <Link to={`/cases/${run.testCaseId}`} className="text-sm text-slate-500 wrap-anywhere hover:underline">← {run.testCaseName}</Link>
          <div className="flex items-center gap-3">
            <h1 className="text-xl font-semibold">Run #{run.id}</h1>
            <StatusBadge status={run.status} />
          </div>
        </div>
        {!isActive(run.status) && (
          <div className="flex flex-wrap gap-2">
            <Link to={`/cases/${run.testCaseId}`} className="btn-secondary">Sửa test</Link>
            <button className="btn-primary" onClick={rerun} disabled={rerunning}>
              {rerunning ? 'Đang xếp hàng...' : '▶ Chạy lại'}
            </button>
            <a className="btn-secondary" href={api.reportHtmlUrl(run.id)} target="_blank" rel="noreferrer">Báo cáo HTML</a>
            <a className="btn-secondary" href={api.reportPdfUrl(run.id)} download>Tải PDF</a>
          </div>
        )}
      </div>
      <ErrorBox error={error} />

      <div className="card grid gap-4 text-sm md:grid-cols-4">
        <div><div className="text-slate-500">Steps passed</div><div className="font-semibold">{run.passedSteps}/{run.totalSteps}</div></div>
        <div><div className="text-slate-500">Thời gian</div><div className="font-semibold">{fmtMs(run.durationMs)}</div></div>
        <div><div className="text-slate-500">Bắt đầu</div><div className="font-semibold">{fmtDate(run.startedAt)}</div></div>
        <div><div className="text-slate-500">Kết thúc</div><div className="font-semibold">{fmtDate(run.finishedAt)}</div></div>
        {isActive(run.status) && (
          <div className="md:col-span-4">
            <div className="h-2 overflow-hidden rounded-full bg-slate-200">
              <div className="h-full bg-blue-500 transition-all" style={{ width: `${pct}%` }} />
            </div>
          </div>
        )}
        {run.errorMessage && (
          <div className="rounded-md bg-red-50 px-3 py-2 text-red-700 md:col-span-4">{run.errorMessage}</div>
        )}
      </div>

      <div className="card overflow-x-auto">
        <h2 className="mb-3 font-semibold">Log từng step</h2>
        <table className="min-w-full divide-y divide-slate-200">
          <thead>
            <tr>
              <th className="th w-10">#</th>
              <th className="th">Action</th>
              <th className="th">Kết quả</th>
              <th className="th">Message</th>
              <th className="th">Thời gian</th>
              <th className="th">Ảnh</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-slate-100">
            {run.logs.map((l) => (
              <tr key={l.id} className={l.status === 'FAILED' ? 'bg-red-50/50' : ''}>
                <td className="td">{l.stepOrder}</td>
                <td className="td font-mono text-xs">{l.action}</td>
                <td className="td"><StatusBadge status={l.status} /></td>
                <td className="td break-all">{l.message}</td>
                <td className="td whitespace-nowrap">{fmtMs(l.durationMs)}</td>
                <td className="td">
                  {l.hasScreenshot && (
                    <button aria-label={`Phóng to ảnh step ${l.stepOrder}`} onClick={() => setPreview({
                      url: api.screenshotUrl(run.id, l.id),
                      label: `Ảnh chụp step ${l.stepOrder} (${l.action})`,
                    })}>
                      <img src={api.screenshotUrl(run.id, l.id)} alt="" className="h-12 rounded border border-slate-200" />
                    </button>
                  )}
                </td>
              </tr>
            ))}
            {!run.logs.length && (
              <tr>
                <td className="td text-slate-500" colSpan={6}>
                  {isActive(run.status) ? 'Đang khởi động trình duyệt...' : 'Không có log.'}
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      {preview && (
        <Modal label={preview.label} onClose={() => setPreview(null)} className="relative">
          <img src={preview.url} alt={preview.label}
            className="max-h-[calc(100vh-3rem)] max-w-[calc(100vw-3rem)] rounded shadow-2xl" />
          <button data-autofocus onClick={() => setPreview(null)} aria-label="Đóng ảnh" title="Đóng (Esc)"
            className="absolute -top-3 -right-3 flex h-9 w-9 items-center justify-center rounded-full bg-white text-lg text-slate-700 shadow-lg hover:bg-slate-100">
            ✕
          </button>
        </Modal>
      )}
    </div>
  )
}
