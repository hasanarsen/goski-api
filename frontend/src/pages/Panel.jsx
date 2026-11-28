import { useEffect, useMemo, useRef, useState } from 'react'
import { AlertTriangle, ClipboardList, Droplets, Gauge, House, LoaderCircle } from 'lucide-react'
import { Link } from 'react-router-dom'
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'

function toDateInputValue(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function formatPeriodDate(value, options) {
  const [year, month, day] = value.split('-').map(Number)
  return new Intl.DateTimeFormat('tr-TR', options).format(new Date(year, month - 1, day))
}

function formatCubicMeters(value) {
  return `${Number(value).toLocaleString('tr-TR')} m³`
}

function SummaryCard({ icon: Icon, label, value, detail }) {
  return (
    <article className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between gap-4">
        <div>
          <p className="text-sm font-medium text-[#3F3F46]">{label}</p>
          <p className="mt-2 text-2xl font-bold tracking-tight text-[#2D3139]">{value}</p>
          {detail && <p className="mt-1 text-xs text-zinc-500">{detail}</p>}
        </div>
        <span className="flex size-10 items-center justify-center rounded-xl bg-[#FFD45C]/25 text-[#2D3139]">
          <Icon aria-hidden="true" className="size-5" />
        </span>
      </div>
    </article>
  )
}

export default function Panel() {
  const today = useMemo(() => new Date(), [])
  const lastYear = useMemo(() => {
    const date = new Date()
    date.setFullYear(date.getFullYear() - 1)
    return date
  }, [])
  const [aboneler, setAboneler] = useState([])
  const [sayaclar, setSayaclar] = useState([])
  const [selectedSayacId, setSelectedSayacId] = useState('')
  const [baslangic, setBaslangic] = useState(toDateInputValue(lastYear))
  const [bitis, setBitis] = useState(toDateInputValue(today))
  const [chartMode, setChartMode] = useState('daily')
  const [chartResult, setChartResult] = useState(null)
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const chartSectionRef = useRef(null)

  useEffect(() => {
    let active = true
    Promise.all([axiosClient.get('/aboneler/me'), axiosClient.get('/sayaclar/me')])
      .then(([aboneResponse, sayacResponse]) => {
        if (!active) return
        const nextAboneler = aboneResponse.data || []
        const nextSayaclar = sayacResponse.data || []
        setAboneler(nextAboneler)
        setSayaclar(nextSayaclar)
        if (nextSayaclar.length) setSelectedSayacId(String(nextSayaclar[0].id))
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Abonelik bilgileriniz yüklenemedi.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  useEffect(() => {
    if (!selectedSayacId) return undefined

    let active = true
    const key = JSON.stringify([selectedSayacId, baslangic, bitis])
    axiosClient
      .get(`/sayaclar/${selectedSayacId}/tuketim`, {
        params: {
          ...(baslangic ? { baslangic } : {}),
          ...(bitis ? { bitis } : {}),
        },
      })
      .then(({ data }) => {
        if (active) setChartResult({ key, data: data || [] })
      })
      .catch((error) => {
        if (!active) return
        setChartResult({
          key,
          errorMessage: getErrorMessage(error, 'Tüketim verileri yüklenemedi.'),
        })
      })

    return () => {
      active = false
    }
  }, [selectedSayacId, baslangic, bitis])

  const aktifAboneler = aboneler.filter((item) => item.durum === 'AKTIF')
  const aktifSayacSayisi = sayaclar.filter((sayac) => sayac.durum === 'AKTIF').length
  const supheliSayaclar = sayaclar.filter((sayac) => sayac.kacakSuphesi === true)
  const abone = aktifAboneler[0] || aboneler[0]
  const selectedSayac = sayaclar.find((sayac) => String(sayac.id) === selectedSayacId)
  const chartKey = JSON.stringify([selectedSayacId, baslangic, bitis])
  const chartLoading = Boolean(selectedSayacId) && chartResult?.key !== chartKey
  const chartError = chartResult?.key === chartKey ? chartResult.errorMessage : ''
  const chartData = useMemo(
    () => {
      const readings = (chartResult?.key === chartKey ? chartResult.data || [] : [])
        .map((item, index) => ({ ...item, originalIndex: index }))
        .sort((a, b) => {
          const timeDifference = new Date(a.okumaZamani).getTime() - new Date(b.okumaZamani).getTime()
          return timeDifference || a.originalIndex - b.originalIndex
        })

      return readings.map((item, index) => {
        const endeksM3 = Number(item.endeksM3 || 0)
        const previousIndex = index === 0 ? null : Number(readings[index - 1].endeksM3 || 0)
        const tuketimM3 = previousIndex === null ? 0 : endeksM3 - previousIndex
        return {
          ...item,
          endeksM3,
          tuketimM3,
          tarih: String(item.okumaZamani || item.donem || '').slice(0, 10),
        }
      })
    },
    [chartKey, chartResult],
  )
  const groupedChartData = useMemo(() => {
    const groups = new Map()
    chartData.forEach((item) => {
      const donem = chartMode === 'daily' ? item.tarih : item.tarih.slice(0, 7)
      const group = groups.get(donem) || {
        donem,
        tuketimM3: 0,
        endeksM3: item.endeksM3,
      }
      group.tuketimM3 += item.tuketimM3
      group.endeksM3 = item.endeksM3
      groups.set(donem, group)
    })

    return [...groups.values()].map((item) => ({
      ...item,
      donemEtiketi:
        chartMode === 'daily'
          ? formatPeriodDate(item.donem, { day: 'numeric', month: 'short' }).replace('.', '')
          : formatPeriodDate(`${item.donem}-01`, { month: 'short', year: 'numeric' }).replace('.', ''),
      tamDonemEtiketi:
        chartMode === 'daily'
          ? formatPeriodDate(item.donem, { day: 'numeric', month: 'long', year: 'numeric' })
          : formatPeriodDate(`${item.donem}-01`, { month: 'long', year: 'numeric' }),
    }))
  }, [chartData, chartMode])
  const filteredConsumption = groupedChartData.reduce((total, item) => total + item.tuketimM3, 0)

  return (
    <div className="space-y-6">
      <PageHeader title="Abone Paneli" description="Abonelik özetinizi ve su tüketiminizi takip edin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}

      {loading ? (
        <div className="flex items-center gap-2 rounded-2xl border border-zinc-200 bg-white p-8 text-sm text-[#3F3F46]">
          <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
          Abonelik bilgileriniz yükleniyor…
        </div>
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <SummaryCard
              icon={House}
              label="Abone numarası"
              value={abone?.aboneNo || sayaclar[0]?.aboneNo || 'Henüz yok'}
              detail={abone?.adSoyad || 'Abonelik kaydı bulunamadı'}
            />
            <SummaryCard
              icon={Droplets}
              label="Abone tipi"
              value={abone?.aboneTipi || 'Henüz yok'}
              detail={`${aboneler.length} abonelik kaydı`}
            />
            <SummaryCard
              icon={Gauge}
              label="Aktif sayaç"
              value={aktifSayacSayisi}
              detail={`${sayaclar.length} sayaç kaydı`}
            />
            <SummaryCard
              icon={ClipboardList}
              label="Aktif abonelik"
              value={aktifAboneler.length}
              detail={`${aboneler.length} toplam abonelik kaydı`}
            />
          </div>

          {supheliSayaclar.length > 0 && (
            <AlertBox variant="error">
              <div className="space-y-3">
                <p className="inline-flex items-center gap-2 font-semibold">
                  <AlertTriangle aria-hidden="true" className="size-4" />
                  Kaçak şüphesi tespit edilen sayaçlar:
                </p>
                <ul className="space-y-2">
                  {supheliSayaclar.map((sayac) => (
                    <li
                      key={sayac.id}
                      className="flex flex-col gap-2 rounded-lg border border-red-200/80 bg-white/70 p-3 sm:flex-row sm:items-center sm:justify-between"
                    >
                      <span className="font-medium">
                        {sayac.seriNo} · Abone: {sayac.aboneNo}
                        {sayac.konum ? ` · Konum: ${sayac.konum}` : ''}
                      </span>
                      <button
                        className="w-fit rounded-lg bg-[#2D3139] px-3 py-2 text-xs font-semibold text-white transition hover:bg-[#3F3F46]"
                        onClick={() => {
                          setSelectedSayacId(String(sayac.id))
                          chartSectionRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
                        }}
                        type="button"
                      >
                        Grafikte Göster
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            </AlertBox>
          )}

          {aktifAboneler.length > 0 && sayaclar.length > 0 ? (
            <section
              ref={chartSectionRef}
              className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm sm:p-6"
            >
              <div className="flex flex-col gap-5">
                <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                  <div>
                    <h2 className="text-lg font-bold text-[#2D3139]">Su tüketimi</h2>
                    <p className="mt-1 text-sm text-zinc-600">
                      {selectedSayac
                        ? `Sayaç ${selectedSayac.seriNo} için dönemlik tüketim ve endeks`
                        : 'Sayaç seçin'}
                    </p>
                  </div>
                  <div
                    aria-label="Grafik görünümü"
                    className="inline-flex w-fit rounded-xl border border-zinc-200 bg-[#FAF9F5] p-1"
                    role="group"
                  >
                    {[
                      { value: 'daily', label: 'Günlük' },
                      { value: 'monthly', label: 'Aylık' },
                    ].map((mode) => (
                      <button
                        key={mode.value}
                        aria-pressed={chartMode === mode.value}
                        className={`rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${
                          chartMode === mode.value
                            ? 'bg-white text-[#2D3139] shadow-sm'
                            : 'text-zinc-500 hover:text-[#2D3139]'
                        }`}
                        onClick={() => setChartMode(mode.value)}
                        type="button"
                      >
                        {mode.label}
                      </button>
                    ))}
                  </div>
                </div>
                <div className="grid gap-3 sm:grid-cols-3 lg:ml-auto">
                  {sayaclar.length > 1 && (
                    <label className="text-xs font-semibold text-[#3F3F46]">
                      Sayaç
                      <select
                        className="mt-1.5 block min-w-48 rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                        onChange={(event) => setSelectedSayacId(event.target.value)}
                        value={selectedSayacId}
                      >
                        {sayaclar.map((sayac) => (
                          <option key={sayac.id} value={sayac.id}>
                            {sayac.seriNo} · {sayac.durum}
                            {sayac.kacakSuphesi === true ? ' · Kaçak Şüphesi' : ''}
                          </option>
                        ))}
                      </select>
                    </label>
                  )}
                  <label className="text-xs font-semibold text-[#3F3F46]">
                    Başlangıç tarihi
                    <input
                      className="mt-1.5 block rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                      max={bitis || undefined}
                      onChange={(event) => setBaslangic(event.target.value)}
                      type="date"
                      value={baslangic}
                    />
                  </label>
                  <label className="text-xs font-semibold text-[#3F3F46]">
                    Bitiş tarihi
                    <input
                      className="mt-1.5 block rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                      min={baslangic || undefined}
                      onChange={(event) => setBitis(event.target.value)}
                      type="date"
                      value={bitis}
                    />
                  </label>
                </div>
              </div>

              {chartError && <AlertBox variant="error" className="mt-5">{chartError}</AlertBox>}
              {!chartLoading && groupedChartData.length > 0 && (
                <p className="mt-5 text-sm font-medium text-[#3F3F46]">
                  Seçili tarih aralığı toplamı:{' '}
                  <span className="font-bold text-[#2D3139]">{formatCubicMeters(filteredConsumption)}</span>
                </p>
              )}
              <div className="mt-6 h-[340px] w-full">
                {chartLoading ? (
                  <div className="flex h-full items-center justify-center gap-2 text-sm text-zinc-500">
                    <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
                    Tüketim verileri yükleniyor…
                  </div>
                ) : groupedChartData.length ? (
                  <ResponsiveContainer width="100%" height="100%">
                    {chartMode === 'monthly' ? (
                      <BarChart data={groupedChartData} margin={{ top: 12, right: 12, left: 0, bottom: 8 }}>
                        <CartesianGrid stroke="#E4E4E7" strokeDasharray="4 4" vertical={false} />
                        <XAxis dataKey="donemEtiketi" tick={{ fill: '#71717A', fontSize: 12 }} />
                        <YAxis tick={{ fill: '#71717A', fontSize: 12 }} />
                        <Tooltip
                          content={({ active, payload }) => {
                            if (!active || !payload?.length) return null
                            const point = payload[0].payload
                            return (
                              <div className="rounded-xl border border-zinc-200 bg-white p-3 text-sm shadow-lg">
                                <p className="font-semibold text-[#2D3139]">{point.tamDonemEtiketi}</p>
                                <p className="mt-1 text-zinc-600">Aylık tüketim: {formatCubicMeters(point.tuketimM3)}</p>
                                <p className="text-zinc-600">Son endeks: {formatCubicMeters(point.endeksM3)}</p>
                              </div>
                            )
                          }}
                        />
                        <Bar dataKey="tuketimM3" fill="#FFD45C" name="Aylık tüketim" radius={[5, 5, 0, 0]} />
                      </BarChart>
                    ) : (
                      <AreaChart data={groupedChartData} margin={{ top: 12, right: 12, left: 0, bottom: 8 }}>
                        <CartesianGrid stroke="#E4E4E7" strokeDasharray="4 4" vertical={false} />
                        <XAxis dataKey="donemEtiketi" tick={{ fill: '#71717A', fontSize: 12 }} />
                        <YAxis tick={{ fill: '#71717A', fontSize: 12 }} />
                        <Tooltip
                          content={({ active, payload }) => {
                            if (!active || !payload?.length) return null
                            const point = payload[0].payload
                            return (
                              <div className="rounded-xl border border-zinc-200 bg-white p-3 text-sm shadow-lg">
                                <p className="font-semibold text-[#2D3139]">{point.tamDonemEtiketi}</p>
                                <p className="mt-1 text-zinc-600">Günlük tüketim: {formatCubicMeters(point.tuketimM3)}</p>
                                <p className="text-zinc-600">Son endeks: {formatCubicMeters(point.endeksM3)}</p>
                              </div>
                            )
                          }}
                        />
                        <Area
                          dataKey="tuketimM3"
                          fill="#FFD45C"
                          fillOpacity={0.3}
                          name="Günlük tüketim"
                          stroke="#EAB308"
                          strokeWidth={2}
                          type="monotone"
                        />
                      </AreaChart>
                    )}
                  </ResponsiveContainer>
                ) : (
                  <div className="flex h-full items-center justify-center rounded-xl bg-[#FAF9F5] px-5 text-center text-sm text-zinc-600">
                    Seçilen sayaç ve tarih aralığı için henüz okuma verisi bulunmuyor.
                  </div>
                )}
              </div>
            </section>
          ) : (
            <section className="rounded-2xl border border-dashed border-zinc-300 bg-white px-6 py-12 text-center">
              <span className="mx-auto flex size-12 items-center justify-center rounded-2xl bg-[#FFD45C]/25 text-[#2D3139]">
                <Droplets aria-hidden="true" className="size-6" />
              </span>
              {errorMessage ? (
                <>
                  <h2 className="mt-4 text-lg font-bold text-[#2D3139]">Abonelik bilgileriniz görüntülenemiyor</h2>
                  <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-zinc-600">
                    Abonelik durumunuz yüklendiğinde su tüketimi ve sayaç bilgileri burada gösterilecektir.
                  </p>
                </>
              ) : aktifAboneler.length > 0 ? (
                <>
                  <h2 className="mt-4 text-lg font-bold text-[#2D3139]">Henüz sayaç kaydınız yok</h2>
                  <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-zinc-600">
                    Aktif aboneliğiniz için sayaç tanımlandığında tüketim okumalarınız burada görüntülenecektir.
                  </p>
                </>
              ) : (
                <>
                  <h2 className="mt-4 text-lg font-bold text-[#2D3139]">Henüz aktif aboneliğiniz yok</h2>
                  <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-zinc-600">
                    Su tüketiminizi görüntülemek ve hizmetlerden yararlanmak için aktif bir aboneliğiniz olmalıdır.
                  </p>
                  <Link
                    className="mt-5 inline-flex items-center justify-center rounded-xl bg-[#2D3139] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#3F3F46]"
                    to="/abonelikler"
                  >
                    Abonelik Başvurusu Yap
                  </Link>
                </>
              )}
            </section>
          )}
        </>
      )}
    </div>
  )
}
