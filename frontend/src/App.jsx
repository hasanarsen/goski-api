import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import Layout from './components/Layout.jsx'
import { PageHeader } from './components/ui/PageHeader.jsx'
import { useAuth } from './context/useAuth.js'
import Login from './pages/Login.jsx'
import Register from './pages/Register.jsx'
import ProtectedRoute from './routes/ProtectedRoute.jsx'

const abonePages = [
  ['/panel', 'Panelim', 'Tüketim ve abonelik bilgileriniz bir arada.'],
  ['/faturalar', 'Faturalarım', 'Faturalarınızı görüntüleyin ve takip edin.'],
  ['/arizalar', 'Arıza Bildir', 'Arıza bildirimlerinizi oluşturun ve takip edin.'],
  ['/duyurular', 'Duyuru & Haberler', 'Güncel duyuru ve haberleri inceleyin.'],
  ['/bildirimler', 'Bildirimler', 'Size gönderilen bildirimleri görüntüleyin.'],
]

const adminPages = [
  ['/admin/dashboard', 'Dashboard', 'İdare operasyonlarına genel bakış.'],
  ['/admin/aboneler', 'Abone & Sayaç', 'Aboneleri ve sayaç kayıtlarını yönetin.'],
  ['/admin/okumalar', 'Sayaç Okuma', 'Sayaç okuma kayıtlarını yönetin.'],
  ['/admin/arizalar', 'Arıza Yönetimi', 'Arıza bildirimlerini inceleyip yönetin.'],
  ['/admin/duyurular', 'Duyuru Yönetimi', 'Abone duyurularını yönetin.'],
  ['/admin/tarifeler', 'Tarife Yönetimi', 'Tarife ve kademe bilgilerini yönetin.'],
  ['/admin/bildirimler', 'Bildirim Gönder', 'Abonelere bildirim gönderin.'],
]

function Placeholder({ title, description }) {
  return (
    <div className="space-y-6">
      <PageHeader title={title} description={description} />
      <section className="rounded-2xl border border-zinc-200/80 bg-white p-8 shadow-sm">
        <p className="text-sm text-zinc-600">
          Bu alan sonraki geliştirme adımlarında kullanıma açılacaktır.
        </p>
      </section>
    </div>
  )
}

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
          {abonePages.map(([path, title, description]) => (
            <Route
              key={path}
              path={path}
              element={<Placeholder title={title} description={description} />}
            />
          ))}
          {adminPages.map(([path, title, description]) => (
            <Route
              key={path}
              element={<ProtectedRoute allowedRoles={['PERSONEL', 'ADMIN']} />}
            >
              <Route
                path={path}
                element={<Placeholder title={title} description={description} />}
              />
            </Route>
          ))}
        </Route>
      </Route>
      <Route path="/" element={<HomeRedirect />} />
      <Route path="*" element={<HomeRedirect />} />
    </Routes>
  )
}
