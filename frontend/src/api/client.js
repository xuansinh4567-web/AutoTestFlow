const BASE = import.meta.env.VITE_API_BASE ?? '/api'

async function request(method, path, body) {
  const res = await fetch(BASE + path, {
    method,
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  })
  if (res.status === 204) return null
  const data = await res.json().catch(() => null)
  if (!res.ok) {
    const fields = data?.fieldErrors
      ? ' — ' + Object.entries(data.fieldErrors).map(([k, v]) => `${k}: ${v}`).join(', ')
      : ''
    throw new Error((data?.message ?? `HTTP ${res.status}`) + fields)
  }
  return data
}

export const api = {
  // Projects
  listProjects: () => request('GET', '/projects'),
  getProject: (id) => request('GET', `/projects/${id}`),
  createProject: (body) => request('POST', '/projects', body),
  updateProject: (id, body) => request('PUT', `/projects/${id}`, body),
  deleteProject: (id) => request('DELETE', `/projects/${id}`),
  // Suites
  listSuites: (projectId) => request('GET', `/projects/${projectId}/suites`),
  getSuite: (id) => request('GET', `/suites/${id}`),
  createSuite: (projectId, body) => request('POST', `/projects/${projectId}/suites`, body),
  updateSuite: (id, body) => request('PUT', `/suites/${id}`, body),
  deleteSuite: (id) => request('DELETE', `/suites/${id}`),
  // Test cases
  listCases: (suiteId) => request('GET', `/suites/${suiteId}/cases`),
  getCase: (id) => request('GET', `/cases/${id}`),
  createCase: (suiteId, body) => request('POST', `/suites/${suiteId}/cases`, body),
  updateCase: (id, body) => request('PUT', `/cases/${id}`, body),
  deleteCase: (id) => request('DELETE', `/cases/${id}`),
  // Runs
  triggerRun: (caseId) => request('POST', `/cases/${caseId}/runs`),
  listCaseRuns: (caseId) => request('GET', `/cases/${caseId}/runs`),
  recentRuns: (limit = 20) => request('GET', `/runs?limit=${limit}`),
  getRun: (id) => request('GET', `/runs/${id}`),
  triggerSuite: (suiteId) => request('POST', `/suites/${suiteId}/runs`),
  screenshotUrl: (runId, logId) => `${BASE}/runs/${runId}/logs/${logId}/screenshot`,
  // Reports
  reportHtmlUrl: (runId) => `${BASE}/runs/${runId}/report.html`,
  reportPdfUrl: (runId) => `${BASE}/runs/${runId}/report.pdf`,
  // AI
  aiStatus: () => request('GET', '/ai/status'),
  generateSteps: (body) => request('POST', '/ai/generate-steps', body),
  // Stats
  stats: () => request('GET', '/stats'),
  dailyStats: (days = 14) => request('GET', `/stats/daily?days=${days}`),
  topFailing: (limit = 5) => request('GET', `/stats/top-failing?limit=${limit}`),
}

export const isActive = (status) => status === 'PENDING' || status === 'RUNNING'

export const fmtDate = (iso) => (iso ? new Date(iso).toLocaleString('vi-VN') : '—')
export const fmtMs = (ms) => (ms == null ? '—' : ms < 1000 ? `${ms} ms` : `${(ms / 1000).toFixed(1)} s`)
