import { useEffect, useRef, useState } from 'react'
import { Link, useBlocker, useNavigate, useParams } from 'react-router-dom'
import { api, isActive } from '../api/client.js'
import StepEditor, { emptyStep, toPayload } from '../components/StepEditor.jsx'
import RunsTable from '../components/RunsTable.jsx'
import ErrorBox from '../components/ErrorBox.jsx'
import AiGeneratePanel from '../components/AiGeneratePanel.jsx'
import Modal from '../components/Modal.jsx'

const SAMPLE_STEPS = [
  { ...emptyStep(), action: 'NAVIGATE', inputValue: 'https://the-internet.herokuapp.com/login' },
  { ...emptyStep(), action: 'TYPE', locatorType: 'ID', locatorValue: 'username', inputValue: 'tomsmith' },
  { ...emptyStep(), action: 'TYPE', locatorType: 'ID', locatorValue: 'password', inputValue: 'SuperSecretPassword!' },
  { ...emptyStep(), action: 'CLICK', locatorType: 'CSS', locatorValue: 'button[type=submit]' },
  { ...emptyStep(), action: 'ASSERT_TEXT', locatorType: 'ID', locatorValue: 'flash', expectedValue: 'You logged into a secure area!' },
]

export default function TestCasePage() {
  const { caseId, suiteId } = useParams()
  const isNew = !caseId
  const navigate = useNavigate()
  const [form, setForm] = useState({ name: '', description: '', startUrl: '' })
  const [steps, setSteps] = useState([emptyStep()])
  const [runs, setRuns] = useState([])
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState(null)
  const [saving, setSaving] = useState(false)
  // Case có sẵn: chỉ hiện form sau khi tải xong, để không bấm Lưu đè lên case bằng form rỗng
  const [loaded, setLoaded] = useState(isNew)
  const [loadError, setLoadError] = useState(null)
  // Suite chứa case: để nút quay lại về đúng project, không phụ thuộc lịch sử trình duyệt
  const [suite, setSuite] = useState(null)

  // Thay đổi chưa lưu = nội dung form khác bản đã lưu gần nhất.
  // Đọc qua ref vì blocker được gọi lúc điều hướng, có thể ngay sau save() (trước khi render lại).
  const current = JSON.stringify({ form, steps })
  const latest = useRef(current)
  latest.current = current
  const saved = useRef(isNew ? current : null)
  const isDirty = () => saved.current !== null && saved.current !== latest.current
  const dirty = isDirty()

  const blocker = useBlocker(({ currentLocation, nextLocation }) =>
    isDirty() && currentLocation.pathname !== nextLocation.pathname)

  // Đóng tab / reload / gõ URL khác: trình duyệt tự hỏi
  useEffect(() => {
    if (!dirty) return
    const warn = (e) => e.preventDefault()
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [dirty])

  useEffect(() => {
    if (isNew) return
    setLoaded(false)
    setLoadError(null)
    api.getCase(caseId)
      .then((c) => {
        const f = { name: c.name, description: c.description ?? '', startUrl: c.startUrl ?? '' }
        const s = c.steps.map((st) => ({
          ...emptyStep(), ...st,
          locatorType: st.locatorType ?? 'CSS',
          locatorValue: st.locatorValue ?? '',
          inputValue: st.inputValue ?? '',
          expectedValue: st.expectedValue ?? '',
          timeoutMs: st.timeoutMs ?? '',
        }))
        saved.current = JSON.stringify({ form: f, steps: s })
        setLoaded(true)
        setForm(f)
        setSteps(s)
        api.getSuite(c.suiteId).then(setSuite).catch(() => {})
      })
      .catch((e) => setLoadError(e.message))
  }, [caseId])

  useEffect(() => {
    if (isNew) api.getSuite(suiteId).then(setSuite).catch(() => {})
  }, [suiteId])

  // Lịch sử run: poll khi còn run PENDING/RUNNING
  useEffect(() => {
    if (isNew) return
    let alive = true
    let timer
    const load = () =>
      api.listCaseRuns(caseId).then((r) => {
        if (!alive) return
        setRuns(r)
        if (r.some((x) => isActive(x.status))) timer = setTimeout(load, 2000)
      }).catch(() => {})
    load()
    return () => {
      alive = false
      clearTimeout(timer)
    }
  }, [caseId])

  const save = async () => {
    setSaving(true)
    setNotice(null)
    const snapshot = JSON.stringify({ form, steps })
    try {
      const body = { ...form, steps: toPayload(steps) }
      if (isNew) {
        const created = await api.createCase(suiteId, body)
        saved.current = snapshot
        navigate(`/cases/${created.id}`, { replace: true })
      } else {
        await api.updateCase(caseId, body)
        saved.current = snapshot
        setNotice('Đã lưu.')
      }
      setError(null)
      return true
    } catch (e) {
      setError(e.message)
      return false
    } finally {
      setSaving(false)
    }
  }

  // Chuyển step AI (field null) sang dạng form của StepEditor
  const applyAi = (result, mode) => {
    const generated = result.steps.map((s) => ({
      ...emptyStep(),
      action: s.action,
      locatorType: s.locatorType ?? 'CSS',
      locatorValue: s.locatorValue ?? '',
      inputValue: s.inputValue ?? '',
      expectedValue: s.expectedValue ?? '',
      timeoutMs: s.timeoutMs ?? '',
    }))
    const isBlank = steps.length === 1 && !steps[0].inputValue && !steps[0].locatorValue && !steps[0].expectedValue
    setSteps(mode === 'append' && !isBlank ? [...steps, ...generated] : generated)
    if (!form.name.trim() && result.suggestedName) setForm({ ...form, name: result.suggestedName })
    setNotice('Đã áp dụng steps do AI sinh — kiểm tra lại rồi bấm Lưu.')
  }

  const run = async () => {
    if (!(await save())) return
    try {
      const r = await api.triggerRun(caseId)
      navigate(`/runs/${r.id}`)
    } catch (e) {
      setError(e.message)
    }
  }

  if (loadError || !loaded) {
    return (
      <div className="space-y-4">
        <Link to="/projects" className="text-sm text-slate-500 hover:underline">← Projects</Link>
        {loadError ? <ErrorBox error={loadError} /> : <p className="text-sm text-slate-500">Đang tải test case...</p>}
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="min-w-0">
          {suite
            ? <Link to={`/projects/${suite.projectId}`} className="text-sm text-slate-500 wrap-anywhere hover:underline">← Suite {suite.name}</Link>
            : <Link to="/projects" className="text-sm text-slate-500 hover:underline">← Projects</Link>}
          <h1 className="text-xl font-semibold wrap-anywhere">
            {isNew ? 'Test case mới' : form.name || '...'}
            {dirty && <span className="ml-2 align-middle text-xs font-normal text-amber-600">● Chưa lưu</span>}
          </h1>
        </div>
        <div className="flex gap-2">
          {isNew && <button className="btn-secondary" onClick={() => setSteps(SAMPLE_STEPS)}>Dùng mẫu Login</button>}
          <button className="btn-secondary" onClick={save} disabled={saving}>{saving ? 'Đang lưu...' : 'Lưu'}</button>
          {!isNew && <button className="btn-primary" onClick={run} disabled={saving}>▶ Lưu & Chạy</button>}
        </div>
      </div>
      <ErrorBox error={error} />
      {notice && <div className="rounded-md bg-green-50 px-3 py-2 text-sm text-green-700">{notice}</div>}

      <div className="card grid gap-3 md:grid-cols-2">
        <label className="text-sm">Tên *
          <input className="input mt-1" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        </label>
        <label className="text-sm">Start URL (tham khảo)
          <input className="input mt-1" value={form.startUrl} onChange={(e) => setForm({ ...form, startUrl: e.target.value })} />
        </label>
        <label className="text-sm md:col-span-2">Mô tả
          <input className="input mt-1" value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </label>
      </div>

      <AiGeneratePanel startUrl={form.startUrl} onApply={applyAi} />

      <div className="card">
        <h2 className="mb-3 font-semibold">Steps</h2>
        <StepEditor steps={steps} onChange={setSteps} />
      </div>

      {!isNew && (
        <div className="card">
          <h2 className="mb-3 font-semibold">Lịch sử chạy</h2>
          <RunsTable runs={runs} showCase={false} />
        </div>
      )}

      {blocker.state === 'blocked' && (
        <Modal label="Rời trang khi chưa lưu?" onClose={() => blocker.reset()}
          className="w-full max-w-md rounded-lg bg-white p-5 shadow-xl">
          <h2 className="font-semibold">Rời trang khi chưa lưu?</h2>
          <p className="mt-2 text-sm text-slate-600">Những thay đổi trong test case này sẽ bị mất.</p>
          <div className="mt-4 flex justify-end gap-2">
            <button className="btn-secondary" data-autofocus onClick={() => blocker.reset()}>Ở lại</button>
            <button className="btn-danger" onClick={() => blocker.proceed()}>Rời trang, bỏ thay đổi</button>
          </div>
        </Modal>
      )}
    </div>
  )
}
