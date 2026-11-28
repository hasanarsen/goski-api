import { useEffect, useState } from 'react'
import {
  Bell,
  ChevronRight,
  ClipboardList,
  CreditCard,
  FileText,
  Hexagon,
  LayoutDashboard,
  LogOut,
  Menu,
  Megaphone,
  Radio,
  Settings2,
  Users,
  Wrench,
  X,
} from 'lucide-react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import { useAuth } from '../context/useAuth.js'
import { listenForegroundMessages } from '../firebase.js'

const subscriberLinks = [
  { to: '/panel', label: 'Panelim', icon: LayoutDashboard },
  { to: '/abonelikler', label: 'Abonelik Yönetimi', icon: ClipboardList },
  { to: '/faturalar', label: 'Faturalarım', icon: CreditCard },
  { to: '/arizalar', label: 'Arıza Bildir', icon: Wrench },
  { to: '/duyurular', label: 'Duyuru & Haberler', icon: Megaphone },
  { to: '/bildirimler', label: 'Bildirimler', icon: Bell },
]

const managementLinks = [
  { to: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/admin/personeller', label: 'Personel Yönetimi', icon: Users },
  { to: '/admin/aboneler', label: 'Abone Yönetimi', icon: Users },
  { to: '/admin/sayaclar', label: 'Sayaç Yönetimi', icon: Radio },
  { to: '/admin/okumalar', label: 'Sayaç Okuma', icon: Radio },
  { to: '/faturalar', label: 'Tüm Faturalar', icon: CreditCard },
  { to: '/admin/arizalar', label: 'Arıza Yönetimi', icon: Wrench },
  { to: '/admin/duyurular', label: 'Duyuru Yönetimi', icon: Megaphone },
  { to: '/admin/tarifeler', label: 'Tarife Yönetimi', icon: Settings2 },
  { to: '/admin/bildirimler', label: 'Bildirim Gönder', icon: FileText },
  { to: '/bildirimler', label: 'Bildirimler', icon: Bell },
]

function Sidebar({ mobileOpen, closeMobile }) {
  const { user } = useAuth()
  const location = useLocation()
  const isSubscriber = user?.rol === 'ABONE'
  const links = isSubscriber
    ? subscriberLinks
    : managementLinks.filter(({ to }) => to !== '/admin/personeller' || user?.rol === 'ADMIN')
  const menuTitle = isSubscriber ? 'Abone Portalı' : 'Yönetim Paneli'

  function renderLinks(links) {
    return links.map(({ to, label, icon: Icon }) => (
      <NavLink
        key={to}
        to={to}
        onClick={closeMobile}
        className={({ isActive }) =>
          `group flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
            isActive
              ? 'bg-[#2D3139] text-[#FFD45C] shadow-sm'
              : 'text-[#2D3139]/85 hover:bg-black/5 hover:text-[#2D3139]'
          }`
        }
      >
        <Icon aria-hidden="true" className="size-[18px] shrink-0" />
        <span className="flex-1">{label}</span>
        {location.pathname === to && <ChevronRight aria-hidden="true" className="size-4" />}
      </NavLink>
    ))
  }

  return (
    <>
      {mobileOpen && (
        <button
          aria-label="Menüyü kapat"
          className="fixed inset-0 z-40 bg-zinc-950/40 lg:hidden"
          onClick={closeMobile}
        />
      )}
      <aside
        className={`fixed inset-y-0 left-0 z-50 flex w-64 flex-col bg-[#FFD45C] px-4 py-5 text-[#2D3139] transition-transform duration-200 lg:translate-x-0 ${
          mobileOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex h-12 items-center justify-between px-1">
          <div className="flex items-center gap-2.5">
            <span className="flex size-9 items-center justify-center rounded-xl bg-[#2D3139] text-[#FFD45C]">
              <Hexagon aria-hidden="true" className="size-5 stroke-[2.4]" />
            </span>
            <span className="text-base font-extrabold tracking-tight">GoSKİ Portal</span>
          </div>
          <button
            aria-label="Menüyü kapat"
            className="rounded-lg p-2 hover:bg-black/5 lg:hidden"
            onClick={closeMobile}
          >
            <X className="size-5" />
          </button>
        </div>

        <div className="mt-9 flex-1 space-y-7 overflow-y-auto">
          <section aria-label={menuTitle}>
            <p className="mb-2 px-3 text-[11px] font-bold uppercase tracking-[0.14em] text-[#3F3F46]/75">
              {menuTitle}
            </p>
            <nav className="space-y-1">{renderLinks(links)}</nav>
          </section>
        </div>
        <div className="mt-4 rounded-xl border border-[#2D3139]/10 bg-white/40 p-3">
          <p className="truncate text-xs font-semibold">{user?.email}</p>
          <p className="mt-1 text-[11px] text-[#3F3F46]/80">GoSKİ Abone Hizmetleri</p>
        </div>
      </aside>
    </>
  )
}

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [mobileOpen, setMobileOpen] = useState(false)
  const [unreadCount, setUnreadCount] = useState(0)
  const [notificationError, setNotificationError] = useState('')
  const [pushToast, setPushToast] = useState(null)

  useEffect(() => {
    let active = true
    const handleUnreadCountChanged = (event) => {
      const count = Number(event.detail?.unreadCount)
      if (Number.isFinite(count)) setUnreadCount(count)
    }

    window.addEventListener('goski:unread-count-changed', handleUnreadCountChanged)
    axiosClient
      .get('/bildirimler/okunmamis-sayisi')
      .then(({ data }) => {
        if (active) setUnreadCount(Number(data.okunmamisSayisi) || 0)
      })
      .catch((error) => {
        if (active) setNotificationError(getErrorMessage(error, 'Bildirim sayısı alınamadı.'))
      })

    return () => {
      active = false
      window.removeEventListener('goski:unread-count-changed', handleUnreadCountChanged)
    }
  }, [])

  useEffect(() => {
    let active = true
    let dismissTimer
    let unsubscribe = () => {}

    listenForegroundMessages((payload) => {
      if (!active) return
      setPushToast({
        title: payload.notification?.title || 'GoSKİ',
        message: payload.notification?.body || '',
      })
      window.clearTimeout(dismissTimer)
      dismissTimer = window.setTimeout(() => setPushToast(null), 5000)
      axiosClient.get('/bildirimler/okunmamis-sayisi')
        .then(({ data }) => {
          if (active) setUnreadCount(Number(data.okunmamisSayisi) || 0)
        })
        .catch((error) => {
          if (active) setNotificationError(getErrorMessage(error, 'Bildirim sayısı alınamadı.'))
        })
    }).then((stopListening) => {
      unsubscribe = stopListening
    })

    return () => {
      active = false
      unsubscribe()
      window.clearTimeout(dismissTimer)
    }
  }, [])

  function handleLogout() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <div className="min-h-screen bg-[#FAF9F5] text-[#2D3139]">
      <Sidebar mobileOpen={mobileOpen} closeMobile={() => setMobileOpen(false)} />
      <div className="min-h-screen lg:ml-64">
        {pushToast && (
          <div
            className="fixed right-4 top-20 z-50 w-[min(24rem,calc(100vw-2rem))] rounded-2xl border border-zinc-200 bg-white p-4 shadow-xl"
            role="status"
          >
            <div className="flex items-start gap-3">
              <span className="flex size-9 shrink-0 items-center justify-center rounded-xl bg-[#FFD45C]/30 text-[#2D3139]">
                <Bell className="size-4" />
              </span>
              <div className="min-w-0 flex-1">
                <p className="font-bold text-[#2D3139]">{pushToast.title}</p>
                <p className="mt-1 text-sm text-zinc-600">{pushToast.message}</p>
              </div>
              <button
                aria-label="Bildirimi kapat"
                className="rounded-lg p-1 text-zinc-500 hover:bg-zinc-100"
                onClick={() => setPushToast(null)}
                type="button"
              >
                <X className="size-4" />
              </button>
            </div>
          </div>
        )}
        <header className="sticky top-0 z-30 flex h-[72px] items-center justify-between border-b border-zinc-200/80 bg-white px-4 sm:px-7">
          <div className="flex items-center gap-3">
            <button
              aria-label="Menüyü aç"
              className="rounded-lg p-2 text-zinc-700 hover:bg-zinc-100 lg:hidden"
              onClick={() => setMobileOpen(true)}
            >
              <Menu className="size-5" />
            </button>
            <span className="hidden text-sm font-semibold text-zinc-500 sm:block">
              {user?.rol === 'ABONE' ? 'Abone Portalı' : 'Yönetim Paneli'}
            </span>
          </div>
          <div className="flex items-center gap-2 sm:gap-4">
            <button
              aria-label={`Bildirimler${unreadCount ? `, ${unreadCount} okunmamış` : ''}`}
              className="relative rounded-xl p-2.5 text-[#3F3F46] transition hover:bg-zinc-100 hover:text-[#2D3139]"
              onClick={() => navigate('/bildirimler')}
              title={notificationError || 'Bildirimler'}
            >
              <Bell className="size-5" />
              {unreadCount > 0 && (
                <span className="absolute right-1 top-1 flex min-h-4 min-w-4 items-center justify-center rounded-full bg-[#FFD45C] px-1 text-[10px] font-bold text-[#2D3139]">
                  {unreadCount > 99 ? '99+' : unreadCount}
                </span>
              )}
            </button>
            <div className="hidden text-right sm:block">
              <p className="max-w-52 truncate text-sm font-semibold">{user?.email}</p>
            </div>
            <span className="rounded-full bg-zinc-100 px-2.5 py-1 text-xs font-semibold text-zinc-700">
              {user?.rol}
            </span>
            <button
              className="flex items-center gap-2 rounded-xl border border-zinc-200 px-3 py-2 text-sm font-semibold text-zinc-700 transition hover:bg-zinc-50"
              onClick={handleLogout}
            >
              <LogOut aria-hidden="true" className="size-4" />
              <span className="hidden sm:inline">Çıkış Yap</span>
            </button>
          </div>
        </header>
        <main className="mx-auto w-full max-w-[1440px] p-4 sm:p-7 lg:p-9">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
