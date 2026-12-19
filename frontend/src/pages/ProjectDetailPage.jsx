import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api/client.js'
import ErrorBox from '../components/ErrorBox.jsx'

function SuiteCard({ suite, onDelete, onError }) {
  const navigate = useNavigate()
  const [cases, setCases] = useState([])
  const [starting, setStarting] = useState(false)

  const runSuite = async () => {
    setStarting(true)
    try {
      await api.triggerSuite(suite.id)
      navigate('/') // dashboard tự refresh 2s/lần khi có run đang chạy
    } catch (e) {
      onError(e.message)
      setStarting(false)
    }
  }

  useEffect(() => {
    api.listCases(suite.id).then(setCases).catch((e) => onError(e.message))
  }, [suite.id])

  const removeCase = async (c) => {
    if (!confirm(`Xóa test case "${c.name}"?`)) return
    try {
      await api.deleteCase(c.id)
      setCases(cases.filter((x) => x.id !== c.id))
    } catch (e) {
      onError(e.message)
    }
  }

  return (
    <div className="card">
      <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
        <div className="min-w-0">
          <h3 className="font-semibold wrap-anywhere">{suite.name}</h3>
          {suite.description && <p className="text-sm text-slate-500">{suite.description}</p>}
        </div>
        <div className="flex flex-wrap gap-2">
          <button className="btn-secondary" onClick={runSuite} disabled={starting || !cases.length}>
            {starting ? 'Đang xếp hàng...' : '▶ Chạy cả suite'}
          </button>
          <Link to={`/suites/${suite.id}/cases/new`} className="btn-primary">+ Test case</Link>
          <button className="btn-danger" onClick={() => onDelete(suite)}>Xóa suite</button>
        </div>
      </div>
      <ul className="divide-y divide-slate-100">
        {cases.map((c) => (
          <li key={c.id} className="flex items-center justify-between gap-2 py-2">
            <Link to={`/cases/${c.id}`} className="min-w-0 text-sm text-indigo-700 wrap-anywhere hover:underline">{c.name}</Link>
            <button className="btn-danger px-2 py-0.5 text-xs" onClick={() => removeCase(c)}>Xóa</button>
          </li>
        ))}
        {!cases.length && <li className="py-2 text-sm text-slate-500">Chưa có test case.</li>}
      </ul>
    </div>
  )
}

export default function ProjectDetailPage() {
  const { projectId } = useParams()
  const [project, setProject] = useState(null)
  const [suites, setSuites] = useState([])
  const [form, setForm] = useState({ name: '', description: '' })
  const [error, setError] = useState(null)

  const load = () => {
    api.getProject(projectId).then(setProject).catch((e) => setError(e.message))
    api.listSuites(projectId).then(setSuites).catch((e) => setError(e.message))
  }
  useEffect(load, [projectId])

  const submit = async (e) => {
    e.preventDefault()
    try {
      await api.createSuite(projectId, form)
      setForm({ name: '', description: '' })
      load()
    } catch (err) {
      setError(err.message)
    }
  }

  const removeSuite = async (s) => {
    if (!confirm(`Xóa suite "${s.name}" và các test case bên trong?`)) return
    try {
      await api.deleteSuite(s.id)
      load()
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="space-y-6">
      <div>
        <Link to="/projects" className="text-sm text-slate-500 hover:underline">← Projects</Link>
        <h1 className="text-xl font-semibold wrap-anywhere">{project?.name ?? '...'}</h1>
        {project?.baseUrl && <p className="text-sm text-slate-500">{project.baseUrl}</p>}
      </div>
      <ErrorBox error={error} />
      <form onSubmit={submit} className="card grid gap-3 md:grid-cols-[1fr_2fr_auto]">
        <input className="input" placeholder="Tên suite *" value={form.name} required
          onChange={(e) => setForm({ ...form, name: e.target.value })} />
        <input className="input" placeholder="Mô tả" value={form.description}
          onChange={(e) => setForm({ ...form, description: e.target.value })} />
        <button className="btn-primary">Tạo suite</button>
      </form>
      <div className="space-y-4">
        {suites.map((s) => (
          <SuiteCard key={s.id} suite={s} onDelete={removeSuite} onError={setError} />
        ))}
        {!suites.length && <p className="text-sm text-slate-500">Chưa có suite nào.</p>}
      </div>
    </div>
  )
}
