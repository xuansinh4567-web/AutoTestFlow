import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api, isActive } from '../api/client.js'
import StepEditor, { emptyStep, toPayload } from '../components/StepEditor.jsx'
import RunsTable from '../components/RunsTable.jsx'
import ErrorBox from '../components/ErrorBox.jsx'
import AiGeneratePanel from '../components/AiGeneratePanel.jsx'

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

  useEffect(() => {
    if (isNew) return
    setLoaded(false)
    setLoadError(null)
    api.getCase(caseId)
      .then((c) => {
        setLoaded(true)
        setForm({ name: c.name, description: c.description ?? '', startUrl: c.startUrl ?? '' })
        setSteps(c.steps.map((s) => ({
          ...emptyStep(), ...s,
          locatorType: s.locatorType ?? 'CSS',
          locatorValue: s.locatorValue ?? '',
          inputValue: s.inputValue ?? '',
          expectedValue: s.expectedValue ?? '',
          timeoutMs: s.timeoutMs ?? '',
        })))
      })
      .catch((e) => setLoadError(e.message))
  }, [caseId])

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
    try {
      const body = { ...form, steps: toPayload(steps) }
      if (isNew) {
        const created = await api.createCase(suiteId, body)
        navigate(`/cases/${created.id}`, { replace: true })
      } else {
        await api.updateCase(caseId, body)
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
          <button onClick={() => navigate(-1)} className="text-sm text-slate-500 hover:underline">← Quay lại</button>
          <h1 className="text-xl font-semibold wrap-anywhere">{isNew ? 'Test case mới' : form.name || '...'}</h1>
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
    </div>
  )
}
