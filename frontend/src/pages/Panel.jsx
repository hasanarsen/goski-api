import { useEffect, useMemo, useState } from 'react'
import { AlertTriangle, Droplets, Gauge, House, LoaderCircle } from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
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

function formatDate(value) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('tr-TR').format(new Date(value))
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
        <span className="flex size-10 items-center justify-center rounded-xl bg-[#FFC629]/25 text-[#2D3139]">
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
  const [chartResult, setChartResult] = useState(null)
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')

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

  const aktifSayacSayisi = sayaclar.filter((sayac) => sayac.durum === 'AKTIF').length
  const kacakSuphesi = sayaclar.some((sayac) => sayac.kacakSuphesi)
  const abone = aboneler[0]
  const selectedSayac = sayaclar.find((sayac) => String(sayac.id) === selectedSayacId)
  const chartKey = JSON.stringify([selectedSayacId, baslangic, bitis])
  const chartLoading = Boolean(selectedSayacId) && chartResult?.key !== chartKey
  const chartError = chartResult?.key === chartKey ? chartResult.errorMessage : ''
  const chartData = useMemo(
    () =>
      (chartResult?.key === chartKey ? chartResult.data || [] : []).map((item) => ({
        ...item,
        donemEtiketi: item.donem || formatDate(item.okumaZamani),
      })),
    [chartKey, chartResult],
  )

  return (
    <div className="space-y-6">
      <PageHeader title="Abone Paneli" description="Aboneliklerinizi ve su tüketiminizi tek ekranda takip edin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}

      {loading ? (
        <div className="flex items-center gap-2 rounded-2xl border border-zinc-200 bg-white p-8 text-sm text-[#3F3F46]">
          <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
          Abonelik bilgileriniz yükleniyor…
        </div>
      ) : (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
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
          </div>

          {kacakSuphesi && (
            <AlertBox variant="error">
              <span className="inline-flex items-center gap-2">
                <AlertTriangle aria-hidden="true" className="size-4" />
                Sayaçlarınızdan en az birinde kaçak şüphesi tespit edildi. Lütfen detayları kontrol edin.
              </span>
            </AlertBox>
          )}

          {sayaclar.length > 0 ? (
            <section className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm sm:p-6">
              <div className="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
                <div>
                  <h2 className="text-lg font-bold text-[#2D3139]">Su tüketimi</h2>
                  <p className="mt-1 text-sm text-zinc-600">
                    {selectedSayac ? `Sayaç ${selectedSayac.seriNo} için dönemlik tüketim ve endeks` : 'Sayaç seçin'}
                  </p>
                </div>
                <div className="grid gap-3 sm:grid-cols-3">
                  {sayaclar.length > 1 && (
                    <label className="text-xs font-semibold text-[#3F3F46]">
                      Sayaç
                      <select
                        className="mt-1.5 block min-w-48 rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F2B705] focus:ring-4 focus:ring-[#FFC629]/20"
                        onChange={(event) => setSelectedSayacId(event.target.value)}
                        value={selectedSayacId}
                      >
                        {sayaclar.map((sayac) => (
                          <option key={sayac.id} value={sayac.id}>
                            {sayac.seriNo} · {sayac.durum}
                          </option>
                        ))}
                      </select>
                    </label>
                  )}
                  <label className="text-xs font-semibold text-[#3F3F46]">
                    Başlangıç tarihi
                    <input
                      className="mt-1.5 block rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F2B705] focus:ring-4 focus:ring-[#FFC629]/20"
                      max={bitis || undefined}
                      onChange={(event) => setBaslangic(event.target.value)}
                      type="date"
                      value={baslangic}
                    />
                  </label>
                  <label className="text-xs font-semibold text-[#3F3F46]">
                    Bitiş tarihi
                    <input
                      className="mt-1.5 block rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F2B705] focus:ring-4 focus:ring-[#FFC629]/20"
                      min={baslangic || undefined}
                      onChange={(event) => setBitis(event.target.value)}
                      type="date"
                      value={bitis}
                    />
                  </label>
                </div>
              </div>

              {chartError && <AlertBox variant="error" className="mt-5">{chartError}</AlertBox>}
              <div className="mt-6 h-[340px] w-full">
                {chartLoading ? (
                  <div className="flex h-full items-center justify-center gap-2 text-sm text-zinc-500">
                    <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
                    Tüketim verileri yükleniyor…
                  </div>
                ) : chartData.length ? (
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={chartData} margin={{ top: 12, right: 12, left: 0, bottom: 8 }}>
                      <CartesianGrid stroke="#E4E4E7" strokeDasharray="4 4" vertical={false} />
                      <XAxis dataKey="donemEtiketi" tick={{ fill: '#71717A', fontSize: 12 }} />
                      <YAxis tick={{ fill: '#71717A', fontSize: 12 }} />
                      <Tooltip
                        contentStyle={{ borderRadius: 12, borderColor: '#E4E4E7' }}
                        formatter={(value, name) => [
                          `${Number(value).toLocaleString('tr-TR')} m³`,
                          name === 'tuketimM3' ? 'Tüketim' : 'Endeks',
                        ]}
                        labelFormatter={(label) => `Dönem: ${label}`}
                      />
                      <Legend
                        formatter={(value) => (value === 'tuketimM3' ? 'Tüketim (m³)' : 'Endeks (m³)')}
                      />
                      <Bar dataKey="tuketimM3" fill="#FFC629" name="tuketimM3" radius={[5, 5, 0, 0]} />
                      <Bar dataKey="endeksM3" fill="#2D3139" name="endeksM3" radius={[5, 5, 0, 0]} />
                    </BarChart>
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
              <span className="mx-auto flex size-12 items-center justify-center rounded-2xl bg-[#FFC629]/25 text-[#2D3139]">
                <Droplets aria-hidden="true" className="size-6" />
              </span>
              <h2 className="mt-4 text-lg font-bold text-[#2D3139]">Henüz sayaç kaydınız yok</h2>
              <p className="mx-auto mt-2 max-w-md text-sm leading-6 text-zinc-600">
                Aboneliğiniz ve sayacınız tanımlandığında tüketim okumalarınız burada görüntülenecektir.
              </p>
            </section>
          )}
        </>
      )}
    </div>
  )
}
