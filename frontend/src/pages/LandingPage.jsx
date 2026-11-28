import { useEffect, useMemo, useRef, useState } from 'react'
import {
  ArrowDown,
  ArrowRight,
  BellRing,
  CalendarDays,
  Check,
  ChevronRight,
  CreditCard,
  Droplets,
  Gauge,
  Hexagon,
  Radio,
  ShieldCheck,
  Wrench,
  X,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import axiosClient from '../api/axiosClient.js'
import { useAuth } from '../context/useAuth.js'

const dateFormatter = new Intl.DateTimeFormat('tr-TR', {
  dateStyle: 'medium',
  timeStyle: 'short',
})

function formatDate(value) {
  if (!value) return 'Belirtilmedi'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? 'Belirtilmedi' : dateFormatter.format(date)
}

function getPortalPath(user) {
  return user?.rol === 'ABONE' ? '/panel' : '/admin/dashboard'
}

function Reveal({ children, className = '', delay = 0 }) {
  const elementRef = useRef(null)
  const [visible, setVisible] = useState(
    () => typeof window === 'undefined' || !('IntersectionObserver' in window),
  )

  useEffect(() => {
    const element = elementRef.current
    if (!element) return undefined

    if (!('IntersectionObserver' in window)) return undefined

    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          setVisible(true)
          observer.disconnect()
        }
      },
      { threshold: 0.12 },
    )
    observer.observe(element)
    return () => observer.disconnect()
  }, [])

  return (
    <div
      className={`landing-reveal ${visible ? 'is-visible' : ''} ${className}`}
      ref={elementRef}
      style={{ transitionDelay: `${delay}ms` }}
    >
      {children}
    </div>
  )
}

function AnnouncementCard({ announcement, onSelect }) {
  return (
    <button
      className="group flex h-full w-full flex-col rounded-2xl border border-zinc-200/80 bg-white p-5 text-left shadow-sm transition hover:-translate-y-1 hover:shadow-lg sm:p-6"
      onClick={() => onSelect(announcement)}
      type="button"
    >
      <span className="flex items-center justify-between gap-3">
        <span className="rounded-full bg-[#FFD45C]/35 px-3 py-1 text-[11px] font-bold tracking-[0.12em] text-[#2D3139]">
          {announcement.tur}
        </span>
        <span className="inline-flex items-center gap-1.5 text-xs text-zinc-500">
          <CalendarDays aria-hidden="true" className="size-3.5" />
          {formatDate(announcement.baslangicZamani)}
        </span>
      </span>
      <span className="mt-5 text-lg font-bold leading-snug text-[#2D3139]">
        {announcement.baslik}
      </span>
      <span className="mt-3 line-clamp-3 flex-1 whitespace-pre-line text-sm leading-6 text-zinc-600">
        {announcement.icerik || 'Duyuru içeriği bulunmuyor.'}
      </span>
      <span className="mt-5 inline-flex items-center gap-2 text-sm font-bold text-[#2D3139]">
        Detayları Gör
        <ArrowRight aria-hidden="true" className="size-4 transition-transform group-hover:translate-x-1" />
      </span>
    </button>
  )
}

function EmptyAnnouncements({ children }) {
  return (
    <div className="rounded-2xl border border-dashed border-zinc-300 bg-white px-6 py-10 text-center text-sm text-zinc-600">
      {children}
    </div>
  )
}

export default function LandingPage() {
  const { user } = useAuth()
  const [scrolled, setScrolled] = useState(false)
  const [announcements, setAnnouncements] = useState([])
  const [announcementsLoaded, setAnnouncementsLoaded] = useState(false)
  const [selectedAnnouncement, setSelectedAnnouncement] = useState(null)
  const portalPath = getPortalPath(user)
  const actionPath = user ? portalPath : '/login'

  useEffect(() => {
    const updateScrollState = () => setScrolled(window.scrollY > 24)
    updateScrollState()
    window.addEventListener('scroll', updateScrollState, { passive: true })
    return () => window.removeEventListener('scroll', updateScrollState)
  }, [])

  useEffect(() => {
    let active = true
    axiosClient
      .get('/duyurular')
      .then(({ data }) => {
        if (active) {
          const sorted = Array.isArray(data)
            ? [...data].sort(
                (left, right) =>
                  new Date(right.baslangicZamani || 0).getTime()
                  - new Date(left.baslangicZamani || 0).getTime(),
              )
            : []
          setAnnouncements(sorted)
        }
      })
      .catch(() => {
        if (active) setAnnouncements([])
      })
      .finally(() => {
        if (active) setAnnouncementsLoaded(true)
      })

    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    if (!selectedAnnouncement) return undefined
    const handleKeyDown = (event) => {
      if (event.key === 'Escape') setSelectedAnnouncement(null)
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [selectedAnnouncement])

  const outages = useMemo(
    () => announcements.filter(({ tur }) => tur === 'KESINTI' || tur === 'BAKIM').slice(0, 3),
    [announcements],
  )
  const news = useMemo(
    () => announcements.filter(({ tur }) => tur === 'GENEL').slice(0, 3),
    [announcements],
  )

  const services = [
    {
      icon: CreditCard,
      title: 'Fatura Sorgula & Öde',
      description: 'Güncel faturalarınızı görüntüleyin, güvenle çevrimiçi ödeyin.',
      path: user ? '/faturalar' : '/login',
    },
    {
      icon: Gauge,
      title: 'Akıllı Tüketim Takibi',
      description: 'Su tüketiminizi ve sayaç okumalarınızı kolayca takip edin.',
      path: user ? portalPath : '/login',
    },
    {
      icon: Wrench,
      title: 'Arıza & Kaçak Bildir',
      description: 'Sorunları bize iletin, başvuru durumunu portalınızdan izleyin.',
      path: user?.rol === 'ABONE' ? '/arizalar' : user ? '/admin/arizalar' : '/login',
    },
    {
      icon: BellRing,
      title: 'Anlık Bildirimler',
      description: 'Duyuru ve işlem güncellemelerinizi tek yerde görüntüleyin.',
      path: user ? '/bildirimler' : '/login',
    },
  ]

  const features = [
    { icon: Radio, title: '7/24 Kaçak Tespiti' },
    { icon: Droplets, title: 'Kademeli Adil Tarife' },
    { icon: BellRing, title: 'Anlık Push Bildirim' },
    { icon: ShieldCheck, title: 'Güvenli Online Ödeme' },
  ]

  return (
    <main className="overflow-hidden bg-[#FAF9F5] text-[#2D3139]">
      <header className="fixed inset-x-0 top-0 z-40 px-3 pt-3 sm:px-6 sm:pt-5">
        <div className="mx-auto flex max-w-[1440px] flex-wrap items-center justify-between gap-3">
          <Link className="flex shrink-0 items-center gap-2.5" to="/" aria-label="GoSKİ ana sayfa">
            <span className="flex size-10 items-center justify-center rounded-xl bg-[#FFD45C] text-[#2D3139] shadow-sm">
              <Hexagon aria-hidden="true" className="size-5 stroke-[2.4]" />
            </span>
            <span className={`hidden text-lg font-extrabold tracking-tight sm:block ${scrolled ? 'text-[#2D3139]' : 'text-white'}`}>
              GoSKİ
            </span>
          </Link>

          <nav
            aria-label="Ana menü"
            className={`order-3 flex w-full items-center justify-center gap-0.5 rounded-full border px-1.5 py-1.5 shadow-sm backdrop-blur-xl sm:order-none sm:w-auto sm:gap-1 sm:px-2 ${
              scrolled ? 'border-zinc-200/80 bg-[#FAF9F5]/95' : 'border-white/30 bg-[#FAF9F5]/90'
            }`}
          >
            {[
              ['Hizmetler', '#hizmetler'],
              ['Planlı Kesintiler', '#kesintiler'],
              ['Haberler', '#haberler'],
              ['İletişim', '#iletisim'],
            ].map(([label, href]) => (
              <a
                className="rounded-full px-2.5 py-2 text-[11px] font-semibold text-[#2D3139] transition hover:bg-[#FFD45C]/45 sm:px-3.5 sm:text-xs"
                href={href}
                key={label}
              >
                {label}
              </a>
            ))}
          </nav>

          <Link
            className="inline-flex shrink-0 items-center gap-2 rounded-full border border-zinc-200/80 bg-[#FAF9F5]/95 px-3.5 py-2.5 text-xs font-bold text-[#2D3139] shadow-sm backdrop-blur-xl transition hover:bg-[#FFD45C] sm:px-5 sm:text-sm"
            to={actionPath}
          >
            {user ? 'Portala Git' : 'Giriş Yap'}
            <ChevronRight aria-hidden="true" className="size-4" />
          </Link>
        </div>
      </header>

      <section className="relative flex min-h-screen items-center bg-[#2D3139]">
        <img
          alt=""
          aria-hidden="true"
          className="absolute inset-0 size-full object-cover object-center"
          src="/images/baraj-hero.jpg"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-[#2D3139]/85 via-[#2D3139]/45 to-[#2D3139]/10" />
        <div className="absolute inset-0 bg-gradient-to-t from-[#2D3139]/70 via-transparent to-[#2D3139]/20" />
        <div className="relative mx-auto flex min-h-screen w-full max-w-[1440px] flex-col justify-center px-6 pb-24 pt-32 sm:px-10 lg:px-16">
          <div className="max-w-3xl">
            <p className="mb-5 inline-flex items-center gap-2 rounded-full border border-white/30 bg-white/10 px-4 py-2 text-xs font-bold uppercase tracking-[0.16em] text-white backdrop-blur-sm">
              <Droplets aria-hidden="true" className="size-4 text-[#FFD45C]" />
              GoSKİ Abone Hizmetleri
            </p>
            <h1 className="max-w-3xl text-4xl font-extrabold leading-[1.08] tracking-tight text-white sm:text-6xl lg:text-7xl">
              Şehrin suyu,
              <span className="block text-[#FFD45C]">dijital güvenceyle.</span>
            </h1>
            <p className="mt-6 max-w-xl text-base leading-7 text-white/85 sm:text-lg sm:leading-8">
              Faturanızdan su tüketiminize kadar tüm abonelik işlemleriniz, güvenli ve kolayca yanınızda.
            </p>
            <Link
              className="mt-9 inline-flex items-center gap-3 rounded-xl bg-[#FFD45C] px-6 py-4 text-sm font-extrabold text-[#2D3139] shadow-lg transition hover:-translate-y-0.5 hover:bg-[#F5C23B] sm:text-base"
              to={actionPath}
            >
              Abonelik İşlemleri
              <ArrowRight aria-hidden="true" className="size-5" />
            </Link>
          </div>
        </div>
        <a
          className="absolute bottom-7 left-1/2 inline-flex -translate-x-1/2 flex-col items-center gap-2 text-xs font-semibold tracking-wide text-white/80 transition hover:text-white"
          href="#hizmetler"
        >
          Aşağı Kaydır
          <ArrowDown aria-hidden="true" className="size-4 animate-bounce" />
        </a>
      </section>

      <section className="px-5 py-20 sm:px-8 sm:py-24 lg:py-28" id="hizmetler">
        <div className="mx-auto max-w-[1280px]">
          <Reveal className="mx-auto mb-11 max-w-2xl text-center sm:mb-14">
            <p className="text-xs font-extrabold uppercase tracking-[0.18em] text-[#3F3F46]">Hizmetlerimiz</p>
            <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-[#2D3139] sm:text-4xl">
              Su hizmetleri, tek noktada
            </h2>
            <p className="mt-4 text-sm leading-6 text-zinc-600 sm:text-base">
              Günlük işlemlerinizi güvenle tamamlayın, ihtiyacınız olan bilgiye kolayca ulaşın.
            </p>
          </Reveal>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {services.map(({ icon: Icon, title, description, path }, index) => (
              <Reveal delay={index * 70} key={title}>
                <Link
                  className="group flex h-full min-h-60 flex-col rounded-2xl border border-zinc-200/80 bg-white p-6 shadow-sm transition hover:-translate-y-1 hover:border-[#FFD45C] hover:shadow-lg"
                  to={path}
                >
                  <span className="flex size-12 items-center justify-center rounded-2xl bg-[#FFD45C]/35 text-[#2D3139] transition group-hover:bg-[#FFD45C]">
                    <Icon aria-hidden="true" className="size-5" />
                  </span>
                  <span className="mt-5 text-lg font-bold leading-snug text-[#2D3139]">{title}</span>
                  <span className="mt-2 flex-1 text-sm leading-6 text-zinc-600">{description}</span>
                  <span className="mt-5 inline-flex items-center gap-2 text-sm font-bold text-[#2D3139]">
                    {user ? 'Portala Git' : 'Giriş Yap'}
                    <ArrowRight aria-hidden="true" className="size-4 transition-transform group-hover:translate-x-1" />
                  </span>
                </Link>
              </Reveal>
            ))}
          </div>
        </div>
      </section>

      <section className="bg-white px-5 py-20 sm:px-8 sm:py-24" id="kesintiler">
        <div className="mx-auto max-w-[1280px]">
          <Reveal className="mb-9 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
            <div className="max-w-2xl">
              <p className="text-xs font-extrabold uppercase tracking-[0.18em] text-[#3F3F46]">Bilgilendirme</p>
              <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-[#2D3139] sm:text-4xl">
                Planlı kesintiler
              </h2>
              <p className="mt-3 text-sm leading-6 text-zinc-600 sm:text-base">
                Su hizmetlerimizi etkileyebilecek güncel kesinti ve bakım çalışmalarını takip edin.
              </p>
            </div>
            <a className="inline-flex items-center gap-2 text-sm font-bold text-[#2D3139] transition hover:text-[#3F3F46]" href="#haberler">
              Tüm duyurular
              <ArrowRight aria-hidden="true" className="size-4" />
            </a>
          </Reveal>
          {announcementsLoaded ? (
            outages.length ? (
              <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
                {outages.map((announcement, index) => (
                  <Reveal delay={index * 70} key={announcement.id}>
                    <AnnouncementCard announcement={announcement} onSelect={setSelectedAnnouncement} />
                  </Reveal>
                ))}
              </div>
            ) : <EmptyAnnouncements>Şu anda yayınlanmış planlı kesinti veya bakım duyurusu bulunmuyor.</EmptyAnnouncements>
          ) : (
            <div aria-label="Duyurular yükleniyor" className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
              {[0, 1, 2].map((item) => (
                <div className="h-52 animate-pulse rounded-2xl bg-[#FAF9F5]" key={item} />
              ))}
            </div>
          )}
        </div>
      </section>

      <section className="px-5 py-20 sm:px-8 sm:py-24" id="haberler">
        <div className="mx-auto max-w-[1280px]">
          <Reveal className="mb-9 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
            <div className="max-w-2xl">
              <p className="text-xs font-extrabold uppercase tracking-[0.18em] text-[#3F3F46]">GoSKİ'den</p>
              <h2 className="mt-3 text-3xl font-extrabold tracking-tight text-[#2D3139] sm:text-4xl">
                Önemli haberler
              </h2>
              <p className="mt-3 text-sm leading-6 text-zinc-600 sm:text-base">
                Abonelerimizi ilgilendiren güncel bilgilere ve duyurulara göz atın.
              </p>
            </div>
          </Reveal>
          {announcementsLoaded ? (
            news.length ? (
              <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
                {news.map((announcement, index) => (
                  <Reveal delay={index * 70} key={announcement.id}>
                    <AnnouncementCard announcement={announcement} onSelect={setSelectedAnnouncement} />
                  </Reveal>
                ))}
              </div>
            ) : <EmptyAnnouncements>Şu anda yayınlanmış önemli haber bulunmuyor.</EmptyAnnouncements>
          ) : (
            <div aria-label="Haberler yükleniyor" className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
              {[0, 1, 2].map((item) => (
                <div className="h-52 animate-pulse rounded-2xl bg-white" key={item} />
              ))}
            </div>
          )}
        </div>
      </section>

      <section className="bg-[#2D3139] px-5 py-16 text-white sm:px-8 sm:py-20">
        <div className="mx-auto max-w-[1280px]">
          <Reveal className="mb-10 max-w-2xl">
            <p className="text-xs font-extrabold uppercase tracking-[0.18em] text-[#FFD45C]">GoSKİ güvencesi</p>
            <h2 className="mt-3 text-3xl font-extrabold tracking-tight sm:text-4xl">
              Akıllı altyapı, kesintisiz güven
            </h2>
          </Reveal>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {features.map(({ icon: Icon, title }, index) => (
              <Reveal delay={index * 70} key={title}>
                <div className="flex h-full items-center gap-4 rounded-2xl border border-white/15 bg-white/5 p-5">
                  <span className="flex size-11 shrink-0 items-center justify-center rounded-xl bg-[#FFD45C] text-[#2D3139]">
                    <Icon aria-hidden="true" className="size-5" />
                  </span>
                  <span className="text-sm font-bold leading-5 text-white sm:text-base">{title}</span>
                </div>
              </Reveal>
            ))}
          </div>
        </div>
      </section>

      <footer className="bg-[#FAF9F5] px-5 pb-8 pt-14 sm:px-8 sm:pt-16" id="iletisim">
        <div className="mx-auto max-w-[1280px]">
          <div className="grid gap-10 border-b border-zinc-200 pb-10 sm:grid-cols-2 lg:grid-cols-[1.4fr_1fr_1fr]">
            <div>
              <Link className="inline-flex items-center gap-2.5" to="/" aria-label="GoSKİ ana sayfa">
                <span className="flex size-10 items-center justify-center rounded-xl bg-[#FFD45C] text-[#2D3139]">
                  <Hexagon aria-hidden="true" className="size-5 stroke-[2.4]" />
                </span>
                <span className="text-lg font-extrabold tracking-tight text-[#2D3139]">GoSKİ</span>
              </Link>
              <p className="mt-4 max-w-sm text-sm leading-6 text-zinc-600">
                Şehrimizin su hizmetleri için güvenilir, şeffaf ve dijital çözümler.
              </p>
            </div>
            <div>
              <h2 className="text-sm font-extrabold text-[#2D3139]">Hızlı Bağlantılar</h2>
              <div className="mt-4 grid gap-3 text-sm text-zinc-600">
                <a className="transition hover:text-[#2D3139]" href="#hizmetler">Hizmetler</a>
                <a className="transition hover:text-[#2D3139]" href="#kesintiler">Planlı Kesintiler</a>
                <a className="transition hover:text-[#2D3139]" href="#haberler">Haberler</a>
                <Link className="transition hover:text-[#2D3139]" to="/login">Abone Girişi</Link>
              </div>
            </div>
            <div>
              <h2 className="text-sm font-extrabold text-[#2D3139]">Acil Arıza Hattı</h2>
              <p className="mt-4 text-sm text-zinc-600">Su ve kanalizasyon arızaları için</p>
              <a className="mt-2 inline-flex items-center gap-2 text-2xl font-extrabold tracking-tight text-[#2D3139]" href="tel:185">
                Alo 185
                <ArrowRight aria-hidden="true" className="size-5 text-[#3F3F46]" />
              </a>
              <p className="mt-2 text-xs text-zinc-500">7 gün 24 saat hizmetinizde</p>
            </div>
          </div>
          <div className="flex flex-col gap-3 pt-6 text-xs text-zinc-500 sm:flex-row sm:items-center sm:justify-between">
            <span>© {new Date().getFullYear()} GoSKİ. Tüm hakları saklıdır.</span>
            <span className="inline-flex items-center gap-2">
              <Check aria-hidden="true" className="size-3.5 text-[#3F3F46]" />
              Güvenli ve kolay su hizmetleri
            </span>
          </div>
        </div>
      </footer>

      {selectedAnnouncement && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-[#2D3139]/70 p-4 backdrop-blur-sm"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setSelectedAnnouncement(null)
          }}
        >
          <section
            aria-labelledby="announcement-modal-title"
            aria-modal="true"
            className="relative max-h-[min(85vh,48rem)] w-full max-w-2xl overflow-y-auto rounded-2xl border border-zinc-200/80 bg-[#FAF9F5] p-6 shadow-2xl sm:p-9"
            role="dialog"
          >
            <button
              aria-label="Duyuru detayını kapat"
              className="absolute right-4 top-4 rounded-full p-2 text-zinc-600 transition hover:bg-zinc-200/70 hover:text-[#2D3139]"
              onClick={() => setSelectedAnnouncement(null)}
              type="button"
            >
              <X aria-hidden="true" className="size-5" />
            </button>
            <span className="inline-flex rounded-full bg-[#FFD45C]/45 px-3 py-1 text-[11px] font-bold tracking-[0.12em] text-[#2D3139]">
              {selectedAnnouncement.tur}
            </span>
            <h2 className="mt-5 pr-8 text-2xl font-extrabold leading-tight tracking-tight text-[#2D3139] sm:text-3xl" id="announcement-modal-title">
              {selectedAnnouncement.baslik}
            </h2>
            <div className="mt-5 grid gap-3 rounded-xl border border-zinc-200 bg-white p-4 text-sm text-zinc-600 sm:grid-cols-2">
              <p>
                <span className="mb-1 block text-xs font-bold uppercase tracking-wide text-[#3F3F46]">Başlangıç</span>
                {formatDate(selectedAnnouncement.baslangicZamani)}
              </p>
              <p>
                <span className="mb-1 block text-xs font-bold uppercase tracking-wide text-[#3F3F46]">Bitiş</span>
                {formatDate(selectedAnnouncement.bitisZamani)}
              </p>
            </div>
            <p className="mt-6 whitespace-pre-wrap text-sm leading-7 text-[#3F3F46] sm:text-base sm:leading-8">
              {selectedAnnouncement.icerik || 'Duyuru içeriği bulunmuyor.'}
            </p>
            <button
              className="mt-8 inline-flex items-center gap-2 rounded-xl bg-[#2D3139] px-5 py-3 text-sm font-bold text-white transition hover:bg-[#3F3F46]"
              onClick={() => setSelectedAnnouncement(null)}
              type="button"
            >
              Kapat
              <X aria-hidden="true" className="size-4" />
            </button>
          </section>
        </div>
      )}
    </main>
  )
}
