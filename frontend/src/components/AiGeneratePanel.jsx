import { useEffect, useState } from 'react'
import { api } from '../api/client.js'

const EXAMPLE =
  'Mở trang đăng nhập, nhập username "tomsmith" và password "SuperSecretPassword!", bấm Login, ' +
  'kiểm tra có thông báo "You logged into a secure area!"'

function describe(s) {
  const loc = s.locatorType ? `${s.locatorType}=${s.locatorValue}` : ''
  const parts = [loc, s.inputValue && `"${s.inputValue}"`, s.expectedValue && `→ "${s.expectedValue}"`,
    s.timeoutMs != null && `${s.timeoutMs} ms`]
  return parts.filter(Boolean).join('  ')
}

/**
 * Sinh steps từ mô tả tự nhiên bằng AI. Kết quả chỉ là bản nháp: người dùng xem rồi
 * chọn "Thay thế" hoặc "Thêm vào cuối" — sau đó vẫn phải bấm Lưu.
 */
export default function AiGeneratePanel({ startUrl, onApply }) {
  const [status, setStatus] = useState(null)
  const [open, setOpen] = useState(false)
  const [description, setDescription] = useState('')
  const [inspectPage, setInspectPage] = useState(true)
  const [loading, setLoading] = useState(false)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let alive = true
    let timer
    // Lỗi mạng (backend chưa lên) ≠ AI tắt → thử lại thay vì kết luận vội
    const load = () => api.aiStatus()
      .then((s) => alive && setStatus(s))
      .catch(() => { if (alive) timer = setTimeout(load, 5000) })
    load()
    return () => { alive = false; clearTimeout(timer) }
  }, [])

  if (!status) return null

  if (!status.enabled) {
    return (
      <div className="rounded-md border border-dashed border-slate-300 px-3 py-2 text-sm text-slate-500">
        ✨ Sinh steps bằng AI đang tắt — đặt biến môi trường <code className="font-mono">GEMINI_API_KEY</code> cho backend để bật.
      </div>
    )
  }

  const generate = async () => {
    setLoading(true)
    setError(null)
    setResult(null)
    try {
      setResult(await api.generateSteps({ description, startUrl: startUrl || null, inspectPage }))
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }

  const apply = (mode) => {
    onApply(result, mode)
    setResult(null)
    setOpen(false)
  }

  if (!open) {
    return (
      <button type="button" className="btn-secondary" onClick={() => setOpen(true)}>✨ Sinh steps bằng AI</button>
    )
  }

  return (
    <div className="card space-y-3 border-indigo-200 bg-indigo-50/40">
      <div className="flex items-center justify-between">
        <h2 className="font-semibold">✨ Sinh steps bằng AI</h2>
        <button type="button" className="text-sm text-slate-500 hover:underline" onClick={() => setOpen(false)}>Đóng</button>
      </div>
      <textarea className="input min-h-24" maxLength={2000} value={description}
        placeholder={`Mô tả luồng test bằng tiếng Việt hoặc tiếng Anh, vd: ${EXAMPLE}`}
        onChange={(e) => setDescription(e.target.value)} />
      <div className="flex flex-wrap items-center gap-4 text-sm">
        <label className="flex items-center gap-2">
          <input type="checkbox" checked={inspectPage} disabled={!startUrl} onChange={(e) => setInspectPage(e.target.checked)} />
          Đọc trang Start URL để lấy locator thật
          {!startUrl && <span className="text-slate-400">(nhập Start URL ở trên)</span>}
        </label>
        <button type="button" className="text-indigo-700 hover:underline" onClick={() => setDescription(EXAMPLE)}>Dùng ví dụ</button>
        <button type="button" className="btn-primary ml-auto" onClick={generate} disabled={loading || !description.trim()}>
          {loading ? 'AI đang sinh...' : 'Sinh steps'}
        </button>
      </div>

      {error && <div className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-700">{error}</div>}

      {result && (
        <div className="space-y-3 rounded-md border border-slate-200 bg-white p-3">
          <div className="flex flex-wrap items-baseline justify-between gap-2 text-sm">
            <span><b>{result.suggestedName ?? 'Kết quả'}</b> · {result.steps.length} step</span>
            <span className="text-xs text-slate-500">
              {result.model}{result.pageInspected ? ` · đã đọc ${result.pageElementCount} phần tử trên trang` : ''}
            </span>
          </div>
          <ol className="space-y-1 text-sm">
            {result.steps.map((s, i) => (
              <li key={i} className="flex gap-2">
                <span className="w-5 text-right text-slate-400">{i + 1}</span>
                <span className="w-28 shrink-0 font-mono text-xs leading-5">{s.action}</span>
                <span className="break-all text-slate-600">{describe(s)}</span>
              </li>
            ))}
          </ol>
          {result.warnings.length > 0 && (
            <ul className="list-disc space-y-0.5 rounded-md bg-amber-50 py-2 pr-3 pl-6 text-xs text-amber-900">
              {result.warnings.map((w, i) => <li key={i}>{w}</li>)}
            </ul>
          )}
          <div className="flex flex-wrap gap-2">
            <button type="button" className="btn-primary" onClick={() => apply('replace')}>Thay thế steps hiện tại</button>
            <button type="button" className="btn-secondary" onClick={() => apply('append')}>Thêm vào cuối</button>
            <span className="self-center text-xs text-slate-500">Kiểm tra lại rồi bấm <b>Lưu</b>.</span>
          </div>
        </div>
      )}
    </div>
  )
}
