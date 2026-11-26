import { useCallback, useEffect, useState } from 'react'
import { Activity, AlertTriangle, Gauge, Users } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { primaryButtonClass } from './adminShared.js'

const kpis = [
  { key: 'gunlukToplamTuketimM3', label: 'Günlük Toplam Tüketim', suffix: 'm³', icon: Activity },
  { key: 'acikArizaSayisi', label: 'Açık Arıza Sayısı', icon: AlertTriangle },
  { key: 'aktifSayacSayisi', label: 'Aktif Sayaç / Toplam Abone', icon: Users, ratio: true },
  { key: 'kacakSupheliSayacSayisi', label: 'Kaçak Şüpheli Sayaç Sayısı', icon: Gauge },
]

export default function AdminDashboard() {
  const [dashboard, setDashboard] = useState(null)
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')
  const [actionId, setActionId] = useState(null)

  const fetchDashboard = useCallback(async () => {
    const { data } = await axiosClient.get('/dashboard')
    return data
  }, [])

  const loadDashboard = useCallback(async () => {
    setErrorMessage('')
    try {
      setDashboard(await fetchDashboard())
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Dashboard verileri yüklenemedi.'))
    } finally {
      setLoading(false)
    }
  }, [fetchDashboard])

  useEffect(() => {
    let active = true
    fetchDashboard()
      .then((data) => { if (active) setDashboard(data) })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Dashboard verileri yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [fetchDashboard])

  async function clearLeak(id) {
    setActionId(id)
    setErrorMessage('')
    try {
      await axiosClient.patch(`/sayaclar/${id}/kacak-temizle`)
      await loadDashboard()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Kaçak şüphesi temizlenemedi.'))
    } finally {
      setActionId(null)
    }
  }

  const numberFormat = new Intl.NumberFormat('tr-TR', { maximumFractionDigits: 3 })

  return (
    <div className="space-y-6">
      <PageHeader title="Yönetim Dashboard" description="Su idaresi operasyonlarının güncel özeti." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {loading ? (
        <div className="rounded-2xl border border-zinc-200 bg-white p-8 text-sm text-zinc-600">Dashboard yükleniyor…</div>
      ) : dashboard && (
        <>
          <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            {kpis.map(({ key, label, suffix, icon: Icon, ratio }) => (
              <article key={key} className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm">
                <div className="flex items-start justify-between gap-3">
                  <p className="text-sm font-semibold text-[#3F3F46]">{label}</p>
                  <span className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-[#FFD45C] text-[#2D3139]">
                    <Icon aria-hidden="true" className="size-5" />
                  </span>
                </div>
                <p className="mt-5 text-3xl font-extrabold tracking-tight text-[#2D3139]">
                  {ratio
                    ? `${numberFormat.format(dashboard.aktifSayacSayisi || 0)} / ${numberFormat.format(dashboard.toplamAboneSayisi || 0)}`
                    : numberFormat.format(dashboard[key] || 0)}
                  {suffix && <span className="ml-1 text-base font-semibold">{suffix}</span>}
                </p>
                {ratio && <p className="mt-1 text-xs text-zinc-500">Aktif sayaç / toplam abone</p>}
              </article>
            ))}
          </section>

          <section className="overflow-hidden rounded-2xl border border-zinc-200/80 bg-white shadow-sm">
            <div className="border-b border-zinc-100 px-5 py-4">
              <h2 className="text-lg font-bold text-[#2D3139]">Kaçak Şüphesi Tespit Edilen Sayaçlar</h2>
              <p className="mt-1 text-sm text-zinc-600">Şüpheli sayaçları inceleyin ve gerekli durumda şüphe kaydını temizleyin.</p>
            </div>
            <div className="overflow-x-auto">
              <table className="w-full min-w-[760px] text-left text-sm">
                <thead className="bg-[#FAF9F5] text-xs uppercase tracking-wide text-[#3F3F46]">
                  <tr>{['Seri No', 'Abone No', 'Abone', 'Konum', 'Durum', 'İşlem'].map((heading) => <th key={heading} className="px-5 py-3">{heading}</th>)}</tr>
                </thead>
                <tbody className="divide-y divide-zinc-100">
                  {(dashboard.kacakSupheliSayaclar || []).map((sayac) => (
                    <tr key={sayac.id}>
                      <td className="px-5 py-4 font-semibold text-[#2D3139]">{sayac.seriNo}</td>
                      <td className="px-5 py-4 text-zinc-600">{sayac.aboneNo}</td>
                      <td className="px-5 py-4 text-zinc-600">{sayac.aboneAdSoyad}</td>
                      <td className="px-5 py-4 text-zinc-600">{sayac.konum}</td>
                      <td className="px-5 py-4"><StatusBadge status={sayac.durum} /></td>
                      <td className="px-5 py-4">
                        <button className={primaryButtonClass} disabled={actionId === sayac.id} onClick={() => clearLeak(sayac.id)} type="button">
                          {actionId === sayac.id ? 'Temizleniyor…' : 'Kaçak Şüphesini Temizle'}
                        </button>
                      </td>
                    </tr>
                  ))}
                  {!dashboard.kacakSupheliSayaclar?.length && (
                    <tr><td className="px-5 py-8 text-center text-zinc-500" colSpan="6">Kaçak şüphesi tespit edilen sayaç bulunmuyor.</td></tr>
                  )}
                </tbody>
              </table>
            </div>
          </section>
        </>
      )}
    </div>
  )
}
