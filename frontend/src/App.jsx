import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import DashboardPage from './pages/DashboardPage.jsx'
import ProjectsPage from './pages/ProjectsPage.jsx'
import ProjectDetailPage from './pages/ProjectDetailPage.jsx'
import TestCasePage from './pages/TestCasePage.jsx'
import RunDetailPage from './pages/RunDetailPage.jsx'

export default function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={<DashboardPage />} />
        <Route path="projects" element={<ProjectsPage />} />
        <Route path="projects/:projectId" element={<ProjectDetailPage />} />
        <Route path="suites/:suiteId/cases/new" element={<TestCasePage />} />
        <Route path="cases/:caseId" element={<TestCasePage />} />
        <Route path="runs/:runId" element={<RunDetailPage />} />
        <Route path="*" element={<p className="text-slate-500">Không tìm thấy trang.</p>} />
      </Route>
    </Routes>
  )
}
