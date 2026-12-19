import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createBrowserRouter, RouterProvider } from 'react-router-dom'
import App from './App.jsx'
import './index.css'

// Data router để dùng được useBlocker (cảnh báo rời trang khi chưa lưu).
// Các route vẫn khai báo bằng <Routes> trong App, nên ở đây chỉ cần 1 route bắt mọi đường dẫn.
const router = createBrowserRouter([{ path: '*', element: <App /> }])

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <RouterProvider router={router} />
  </StrictMode>,
)
