import { useCallback, useEffect, useState } from 'react'
import { Plus, Save } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { useAuth } from '../context/useAuth.js'
import { inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const types = ['KONUT', 'TICARI', 'SANAYI']
const emptyTarife = { ad: '', aboneTipi: 'KONUT', gecerlilikBaslangic: '', gecerlilikBitis: '', sabitBedel: '' }
const emptyKademe = { altLimitM3: '', ustLimitM3: '', birimFiyat: '' }

export default function AdminTarifeler() {
  const { user } = useAuth()
  const isAdmin = user?.rol === 'ADMIN'
  const [tarifeler, setTarifeler] = useState([])
  const [form, setForm] = useState(null)
  const [kademeForms, setKademeForms] = useState({})
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const fetchTarifeler = useCallback(async () => {
    const { data } = await axiosClient.get('/tarifeler')
    return data || []
  }, [])

  const loadTarifeler = useCallback(async () => {
    setErrorMessage('')
    try {
      setTarifeler(await fetchTarifeler())
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Tarifeler yüklenemedi.')) }
    finally { setLoading(false) }
  }, [fetchTarifeler])
  useEffect(() => {
    let active = true
    fetchTarifeler()
      .then((data) => { if (active) setTarifeler(data) })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Tarifeler yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [fetchTarifeler])

  async function submitTarife(event) {
    event.preventDefault()
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    const payload = {
      ad: form.ad.trim(),
      aboneTipi: form.aboneTipi,
      gecerlilikBaslangic: form.gecerlilikBaslangic,
      gecerlilikBitis: form.gecerlilikBitis || null,
      sabitBedel: Number(form.sabitBedel),
    }
    try {
      if (form.id) await axiosClient.put(`/tarifeler/${form.id}`, payload)
      else await axiosClient.post('/tarifeler', payload)
      setSuccessMessage(form.id ? 'Tarife güncellendi.' : 'Tarife oluşturuldu.')
      setForm(null)
      await loadTarifeler()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Tarife kaydedilemedi.')) }
    finally { setSaving(false) }
  }

  async function addKademe(tarifeId, event) {
    event.preventDefault()
    const kademe = kademeForms[tarifeId] || emptyKademe
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    const payload = {
      altLimitM3: Number(kademe.altLimitM3),
      ustLimitM3: kademe.ustLimitM3 === '' ? null : Number(kademe.ustLimitM3),
      birimFiyat: Number(kademe.birimFiyat),
    }
    try {
      await axiosClient.post(`/tarifeler/${tarifeId}/kademeler`, payload)
      setSuccessMessage('Tarife kademesi eklendi.')
      setKademeForms({ ...kademeForms, [tarifeId]: { ...emptyKademe } })
      await loadTarifeler()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Kademe eklenemedi.')) }
    finally { setSaving(false) }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Tarife Yönetimi" description="Tarifeleri ve kademeli birim fiyatlarını görüntüleyin." actions={isAdmin && <button className={primaryButtonClass} onClick={() => setForm({ ...emptyTarife })} type="button"><Plus className="size-4" /> Yeni Tarife</button>} />
      {!isAdmin && <AlertBox variant="info">Tarifeler salt-okunur görüntüleniyor. Tarife ve kademe düzenleme yetkisi yalnızca ADMIN rolündedir.</AlertBox>}
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}
      {form && isAdmin && <form className={`${panelClass} grid gap-4 md:grid-cols-2`} onSubmit={submitTarife}>
        <h2 className="text-lg font-bold md:col-span-2">{form.id ? 'Tarife Düzenle' : 'Yeni Tarife'}</h2>
        <label className="text-sm font-semibold text-[#3F3F46]">Tarife Adı<input className={inputClass} onChange={(e) => setForm({ ...form, ad: e.target.value })} required value={form.ad} /></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Abone Tipi<select className={inputClass} onChange={(e) => setForm({ ...form, aboneTipi: e.target.value })} value={form.aboneTipi}>{types.map((type) => <option key={type}>{type}</option>)}</select></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Geçerlilik Başlangıcı<input className={inputClass} onChange={(e) => setForm({ ...form, gecerlilikBaslangic: e.target.value })} required type="date" value={form.gecerlilikBaslangic} /></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Geçerlilik Bitişi (isteğe bağlı)<input className={inputClass} onChange={(e) => setForm({ ...form, gecerlilikBitis: e.target.value })} type="date" value={form.gecerlilikBitis || ''} /></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Sabit Bedel<input className={inputClass} min="0" onChange={(e) => setForm({ ...form, sabitBedel: e.target.value })} required step="0.01" type="number" value={form.sabitBedel} /></label>
        <div className="flex items-end gap-2"><button className={primaryButtonClass} disabled={saving} type="submit"><Save className="size-4" /> Kaydet</button><button className="rounded-xl border px-4 py-2.5 text-sm" onClick={() => setForm(null)} type="button">Vazgeç</button></div>
      </form>}
      {loading ? <div className={`${panelClass} text-sm text-zinc-600`}>Tarifeler yükleniyor…</div> : tarifeler.length ? (
        <div className="grid gap-5 xl:grid-cols-2">{tarifeler.map((tarife) => <article className={panelClass} key={tarife.id}>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div><div className="flex flex-wrap items-center gap-2"><h2 className="text-lg font-bold text-[#2D3139]">{tarife.ad}</h2><StatusBadge status={tarife.aboneTipi} /></div><p className="mt-2 text-sm text-zinc-600">Geçerlilik: {tarife.gecerlilikBaslangic} – {tarife.gecerlilikBitis || 'Süresiz'}</p><p className="mt-1 text-sm text-zinc-600">Sabit bedel: <strong>{tarife.sabitBedel} ₺</strong></p></div>
            {isAdmin && <button className="rounded-xl border px-3 py-2 text-sm font-semibold hover:bg-zinc-50" onClick={() => setForm({ ...tarife, gecerlilikBitis: tarife.gecerlilikBitis || '' })} type="button">Düzenle</button>}
          </div>
          <div className="mt-5 overflow-x-auto"><table className="w-full text-left text-sm"><thead className="text-xs uppercase text-zinc-500"><tr><th className="py-2">Alt Limit (m³)</th><th className="py-2">Üst Limit (m³)</th><th className="py-2">Birim Fiyat</th></tr></thead><tbody className="divide-y">{(tarife.kademeler || []).map((kademe) => <tr key={kademe.id}><td className="py-2">{kademe.altLimitM3}</td><td className="py-2">{kademe.ustLimitM3 ?? 'Sınırsız'}</td><td className="py-2">{kademe.birimFiyat} ₺</td></tr>)}{!tarife.kademeler?.length && <tr><td className="py-3 text-zinc-500" colSpan="3">Henüz kademe eklenmemiş.</td></tr>}</tbody></table></div>
          {isAdmin && <form className="mt-4 grid gap-3 border-t border-zinc-100 pt-4 sm:grid-cols-4" onSubmit={(event) => addKademe(tarife.id, event)}>
            {[
              ['altLimitM3', 'Alt limit', true],
              ['ustLimitM3', 'Üst limit (boş = sınırsız)', false],
              ['birimFiyat', 'Birim fiyat', true],
            ].map(([key, label, required]) => <label className="text-xs font-semibold text-[#3F3F46]" key={key}>{label}<input className={inputClass} min="0" onChange={(e) => setKademeForms({ ...kademeForms, [tarife.id]: { ...(kademeForms[tarife.id] || emptyKademe), [key]: e.target.value } })} required={required} step="0.001" type="number" value={(kademeForms[tarife.id] || emptyKademe)[key]} /></label>)}
            <button className={`${primaryButtonClass} self-end`} disabled={saving} type="submit"><Plus className="size-4" /> Kademe Ekle</button>
          </form>}
        </article>)}</div>
      ) : <div className={`${panelClass} text-center text-sm text-zinc-600`}>Henüz tarife tanımlanmamış.</div>}
    </div>
  )
}
