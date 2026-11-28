import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/useAuth.js'

export default function ProtectedRoute({ allowedRoles }) {
  const { user, loading } = useAuth()
  const location = useLocation()

  if (loading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#FAF9F5]">
        <div className="flex items-center gap-3 rounded-2xl border border-zinc-200/80 bg-white px-5 py-4 text-sm text-zinc-600 shadow-sm">
          <span className="size-4 animate-spin rounded-full border-2 border-[#FFD45C] border-t-transparent" />
          Oturumunuz yükleniyor…
        </div>
      </div>
    )
  }

  if (!user) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  if (allowedRoles && !allowedRoles.includes(user.rol)) {
    return <Navigate to={user.rol === 'ABONE' ? '/panel' : '/admin/dashboard'} replace />
  }

  return <Outlet />
}
