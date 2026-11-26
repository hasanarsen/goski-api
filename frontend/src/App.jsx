import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import { useAuth } from './context/useAuth.js'
import AdminAboneler from './pages/AdminAboneler.jsx'
import AdminArizalar from './pages/AdminArizalar.jsx'
import AdminBildirimler from './pages/AdminBildirimler.jsx'
import AdminDashboard from './pages/AdminDashboard.jsx'
import AdminDuyurular from './pages/AdminDuyurular.jsx'
import AdminOkumalar from './pages/AdminOkumalar.jsx'
import AdminTarifeler from './pages/AdminTarifeler.jsx'
import Arizalar from './pages/Arizalar.jsx'
import Bildirimler from './pages/Bildirimler.jsx'
import Duyurular, { DuyuruDetay } from './pages/Duyurular.jsx'
import Faturalar from './pages/Faturalar.jsx'
import Login from './pages/Login.jsx'
import Panel from './pages/Panel.jsx'
import Register from './pages/Register.jsx'
import ProtectedRoute from './routes/ProtectedRoute.jsx'

function HomeRedirect() {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return <div className="p-8 text-sm text-zinc-600">Oturumunuz kontrol ediliyor…</div>
  }

  return (
    <Navigate
      replace
      to={user ? (user.rol === 'ABONE' ? '/panel' : '/admin/dashboard') : '/login'}
      state={{ from: location }}
    />
  )
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route element={<ProtectedRoute />}>
        <Route element={<Layout />}>
          <Route element={<ProtectedRoute allowedRoles={['ABONE']} />}>
            <Route path="/panel" element={<Panel />} />
            <Route path="/arizalar" element={<Arizalar />} />
          </Route>
          <Route path="/faturalar" element={<Faturalar />} />
          <Route path="/duyurular" element={<Duyurular />} />
          <Route path="/duyurular/:id" element={<DuyuruDetay />} />
          <Route path="/bildirimler" element={<Bildirimler />} />
          <Route element={<ProtectedRoute allowedRoles={['PERSONEL', 'ADMIN']} />}>
            <Route path="/admin/dashboard" element={<AdminDashboard />} />
            <Route path="/admin/aboneler" element={<AdminAboneler />} />
            <Route path="/admin/okumalar" element={<AdminOkumalar />} />
            <Route path="/admin/arizalar" element={<AdminArizalar />} />
            <Route path="/admin/duyurular" element={<AdminDuyurular />} />
            <Route path="/admin/tarifeler" element={<AdminTarifeler />} />
            <Route path="/admin/bildirimler" element={<AdminBildirimler />} />
          </Route>
        </Route>
      </Route>
      <Route path="/" element={<HomeRedirect />} />
      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  )
}
