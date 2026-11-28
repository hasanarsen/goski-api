import { useCallback, useEffect, useMemo, useState } from 'react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { formatDateTime, secondaryButtonClass } from './adminShared.js'

const statuses = ['TUMU', 'ACIK', 'ATANDI', 'COZULDU']
const categories = ['TUMU', 'KESINTI', 'KACAK', 'DUSUK_BASINC', 'SAYAC', 'DIGER']

export default function AdminArizalar() {
  const [arizalar, setArizalar] = useState([])
  const [status, setStatus] = useState('TUMU')
  const [category, setCategory] = useState('TUMU')
  const [loading, setLoading] = useState(true)
  const [busyId, setBusyId] = useState(null)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const fetchArizalar = useCallback(async () => {
    const { data } = await axiosClient.get('/arizalar')
    return data || []
  }, [])

  const loadArizalar = useCallback(async () => {
    setErrorMessage('')
    try {
      setArizalar(await fetchArizalar())
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Arıza kayıtları yüklenemedi.')) }
    finally { setLoading(false) }
  }, [fetchArizalar])
  useEffect(() => {
    let active = true
    fetchArizalar()
      .then((data) => { if (active) setArizalar(data) })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Arıza kayıtları yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [fetchArizalar])

  const filtered = useMemo(() => arizalar.filter((ariza) =>
    (status === 'TUMU' || ariza.durum === status)
    && (category === 'TUMU' || ariza.kategori === category),
  ), [arizalar, category, status])

  async function act(id, action) {
    setBusyId(id); setErrorMessage(''); setSuccessMessage('')
    try {
      await axiosClient.patch(`/arizalar/${id}/${action}`)
      setSuccessMessage(action === 'ata' ? 'Arıza üzerinize atandı.' : 'Arıza çözüldü olarak işaretlendi.')
      await loadArizalar()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Arıza işlemi tamamlanamadı.')) }
    finally { setBusyId(null) }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Arıza Yönetimi" description="Arıza kayıtlarını duruma ve kategoriye göre inceleyip yönetin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}
      <div className="flex flex-wrap gap-3 rounded-2xl border border-zinc-200 bg-white p-4">
        <label className="text-sm font-semibold text-[#3F3F46]">Durum<select className="ml-2 rounded-xl border border-zinc-200 bg-white px-3 py-2 text-sm text-[#2D3139]" onChange={(e) => setStatus(e.target.value)} value={status}>{statuses.map((value) => <option key={value} value={value}>{value === 'TUMU' ? 'Tümü' : value}</option>)}</select></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Kategori<select className="ml-2 rounded-xl border border-zinc-200 bg-white px-3 py-2 text-sm text-[#2D3139]" onChange={(e) => setCategory(e.target.value)} value={category}>{categories.map((value) => <option key={value} value={value}>{value === 'TUMU' ? 'Tümü' : value.replaceAll('_', ' ')}</option>)}</select></label>
        <span className="ml-auto self-center text-sm text-zinc-500">{filtered.length} kayıt</span>
      </div>
      {loading ? <div className="rounded-2xl border border-zinc-200 bg-white p-8 text-sm text-zinc-600">Arıza kayıtları yükleniyor…</div> : filtered.length ? (
        <div className="space-y-3">
          {filtered.map((ariza) => (
            <article className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm" key={ariza.id}>
              <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2"><h2 className="font-bold text-[#2D3139]">{ariza.baslik}</h2><StatusBadge status={ariza.durum} /><StatusBadge status={ariza.kategori} /></div>
                  <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-zinc-600">{ariza.aciklama}</p>
                  <p className="mt-3 text-xs text-zinc-500">Abone: {ariza.aboneNo} · {ariza.aboneAdSoyad} · Oluşturulma: {formatDateTime(ariza.olusturmaZamani)}</p>
                  <p className="mt-1 text-xs text-zinc-500">Atanan: {ariza.atananPersonelEmail || 'Atanmadı'}{ariza.cozumZamani && ` · Çözüm: ${formatDateTime(ariza.cozumZamani)}`}</p>
                </div>
                {ariza.durum !== 'COZULDU' && <div className="flex shrink-0 flex-wrap gap-2">
                  <button className={secondaryButtonClass} disabled={busyId === ariza.id} onClick={() => act(ariza.id, 'ata')} type="button">{ariza.atananPersonelId ? 'Üzerime Al / Ata' : 'Üzerime Al'}</button>
                  <button className="rounded-xl bg-emerald-700 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-emerald-800 disabled:opacity-60" disabled={busyId === ariza.id} onClick={() => act(ariza.id, 'coz')} type="button">Çözüldü İşaretle</button>
                </div>}
              </div>
            </article>
          ))}
        </div>
      ) : <div className="rounded-2xl border border-dashed border-zinc-300 bg-white p-10 text-center text-sm text-zinc-600">Bu filtrelerle eşleşen arıza kaydı yok.</div>}
    </div>
  )
}
