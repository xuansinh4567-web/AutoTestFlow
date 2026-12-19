import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, fmtDate } from '../api/client.js'
import ErrorBox from '../components/ErrorBox.jsx'

const EMPTY = { name: '', baseUrl: '', description: '' }

export default function ProjectsPage() {
  const [projects, setProjects] = useState([])
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState(null)

  const load = () => api.listProjects().then(setProjects).catch((e) => setError(e.message))
  useEffect(() => {
    load()
  }, [])

  const submit = async (e) => {
    e.preventDefault()
    try {
      await api.createProject(form)
      setForm(EMPTY)
      setError(null)
      load()
    } catch (err) {
      setError(err.message)
    }
  }

  const remove = async (p) => {
    if (!confirm(`Xóa project "${p.name}" và toàn bộ suite/case/run bên trong?`)) return
    try {
      await api.deleteProject(p.id)
      load()
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="space-y-6">
      <h1 className="text-xl font-semibold">Projects</h1>
      <ErrorBox error={error} />
      <form onSubmit={submit} className="card grid gap-3 md:grid-cols-[1fr_1fr_2fr_auto]">
        <input className="input" placeholder="Tên project *" value={form.name} required
          onChange={(e) => setForm({ ...form, name: e.target.value })} />
        <input className="input" placeholder="Base URL, vd. https://shop.vn" value={form.baseUrl}
          title="Step NAVIGATE có thể dùng /đường-dẫn, sẽ được nối sau Base URL"
          onChange={(e) => setForm({ ...form, baseUrl: e.target.value })} />
        <input className="input" placeholder="Mô tả" value={form.description}
          onChange={(e) => setForm({ ...form, description: e.target.value })} />
        <button className="btn-primary">Tạo project</button>
      </form>
      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {projects.map((p) => (
          <div key={p.id} className="card flex flex-col gap-1">
            <Link to={`/projects/${p.id}`} className="font-semibold text-indigo-700 wrap-anywhere hover:underline">{p.name}</Link>
            {p.baseUrl && <span className="truncate text-xs text-slate-500">{p.baseUrl}</span>}
            {p.description && <p className="text-sm text-slate-600">{p.description}</p>}
            <div className="mt-2 flex items-center justify-between text-xs text-slate-500">
              <span>{p.suiteCount} suite · {fmtDate(p.createdAt)}</span>
              <button className="btn-danger px-2 py-0.5 text-xs" onClick={() => remove(p)}>Xóa</button>
            </div>
          </div>
        ))}
        {!projects.length && (
          <p className="text-sm text-slate-500">Chưa có project nào — tạo project đầu tiên ở trên.</p>
        )}
      </div>
    </div>
  )
}
