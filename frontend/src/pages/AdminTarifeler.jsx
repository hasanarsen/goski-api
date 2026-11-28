import { useCallback, useEffect, useState } from 'react'
import { Plus, Save, Trash2 } from 'lucide-react'
import axiosClient, { getErrorMessage, updateTarifeKademeleri } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { useAuth } from '../context/useAuth.js'
import { inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const types = ['KONUT', 'TICARI', 'SANAYI']
const emptyTarife = { ad: '', aboneTipi: 'KONUT', gecerlilikBaslangic: '', gecerlilikBitis: '', sabitBedel: '' }
const newKademe = () => ({ ustLimitM3: '', birimFiyat: '' })

export default function AdminTarifeler() {
  const { user } = useAuth()
  const isAdmin = user?.rol === 'ADMIN'
  const [tarifeler, setTarifeler] = useState([])
  const [form, setForm] = useState(null)
  const [kademeEditor, setKademeEditor] = useState(null)
  const [kademeSaving, setKademeSaving] = useState(false)
  const [kademeError, setKademeError] = useState('')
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

  function editKademeler(tarife) {
    const kademeler = tarife.kademeler?.length
      ? tarife.kademeler.map((kademe, index) => ({
          ustLimitM3: index === tarife.kademeler.length - 1
            ? ''
            : String(kademe.ustLimitM3 ?? ''),
          birimFiyat: String(kademe.birimFiyat ?? ''),
        }))
      : [newKademe()]
    setKademeEditor({ tarifeId: tarife.id, kademeler })
    setKademeError('')
  }

  function updateKademe(index, field, value) {
    setKademeEditor((current) => ({
      ...current,
      kademeler: current.kademeler.map((kademe, kademeIndex) => (
        kademeIndex === index ? { ...kademe, [field]: value } : kademe
      )),
    }))
  }

  function addKademe() {
    const kademeler = kademeEditor.kademeler
    const lastIndex = kademeler.length - 1
    const altLimit = lastIndex === 0 ? 0 : Number(kademeler[lastIndex - 1].ustLimitM3)
    if (!Number.isFinite(altLimit) || (lastIndex > 0 && !kademeler[lastIndex - 1].ustLimitM3.trim())) {
      return
    }
    setKademeEditor({
      ...kademeEditor,
      kademeler: [
        ...kademeler.slice(0, -1),
        { ...kademeler[lastIndex], ustLimitM3: String(altLimit + 10) },
        newKademe(),
      ],
    })
  }

  function removeKademe(index) {
    setKademeEditor((current) => ({
      ...current,
      kademeler: current.kademeler.filter((_, kademeIndex) => kademeIndex !== index),
    }))
  }

  async function saveKademeler(event) {
    event.preventDefault()
    setKademeSaving(true)
    setKademeError('')
    try {
      const updatedTarife = await updateTarifeKademeleri(
        kademeEditor.tarifeId,
        kademeEditor.kademeler.map((kademe, index, kademeler) => ({
          altLimitM3: index === 0 ? 0 : Number(kademeler[index - 1].ustLimitM3),
          ustLimitM3: index === kademeler.length - 1 ? null : Number(kademe.ustLimitM3),
          birimFiyat: Number(kademe.birimFiyat),
        })),
      )
      setTarifeler((current) => current.map((tarife) => (
        tarife.id === updatedTarife.id ? updatedTarife : tarife
      )))
      setKademeEditor(null)
      setSuccessMessage('Tarife kademeleri güncellendi.')
    } catch (error) {
      setKademeError(getErrorMessage(error, 'Tarife kademeleri kaydedilemedi.'))
    } finally {
      setKademeSaving(false)
    }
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
        <div className="grid gap-5 xl:grid-cols-2">{tarifeler.map((tarife) => {
          const isEditingKademeler = kademeEditor?.tarifeId === tarife.id
          const kademeler = kademeEditor?.kademeler || []
          const lastIndex = kademeler.length - 1
          const canAddKademe = lastIndex === 0 || (
            kademeler[lastIndex - 1]?.ustLimitM3.trim() !== ''
            && Number.isFinite(Number(kademeler[lastIndex - 1]?.ustLimitM3))
          )
          return <article className={panelClass} key={tarife.id}>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
            <div><div className="flex flex-wrap items-center gap-2"><h2 className="text-lg font-bold text-[#2D3139]">{tarife.ad}</h2><StatusBadge status={tarife.aboneTipi} /></div><p className="mt-2 text-sm text-zinc-600">Geçerlilik: {tarife.gecerlilikBaslangic} – {tarife.gecerlilikBitis || 'Süresiz'}</p><p className="mt-1 text-sm text-zinc-600">Sabit bedel: <strong>{tarife.sabitBedel} ₺</strong></p></div>
            {isAdmin && <div className="flex flex-wrap gap-2">
              <button className="rounded-xl border px-3 py-2 text-sm font-semibold hover:bg-zinc-50" onClick={() => setForm({ ...tarife, gecerlilikBitis: tarife.gecerlilikBitis || '' })} type="button">Düzenle</button>
              <button className="rounded-xl border px-3 py-2 text-sm font-semibold hover:bg-zinc-50" onClick={() => editKademeler(tarife)} type="button">Kademeleri Düzenle</button>
            </div>}
          </div>
          {isAdmin && isEditingKademeler ? <form className="mt-5 border-t border-zinc-100 pt-4" onSubmit={saveKademeler}>
            {kademeError && <AlertBox variant="error">{kademeError}</AlertBox>}
            <div className="mt-3 overflow-x-auto"><table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-zinc-500"><tr><th className="py-2">Alt Limit (m³)</th><th className="py-2">Üst Limit (m³)</th><th className="py-2">Birim Fiyat (₺)</th><th className="py-2"><span className="sr-only">İşlemler</span></th></tr></thead>
              <tbody className="divide-y">{kademeler.map((kademe, index) => {
                const altLimit = index === 0 ? '0' : kademeler[index - 1].ustLimitM3
                const sonKademe = index === lastIndex
                return <tr key={index}>
                  <td className="py-2 pr-2"><input aria-label={`${index + 1}. kademe alt limiti`} className={inputClass} readOnly value={altLimit} /></td>
                  <td className="py-2 pr-2">{sonKademe
                    ? <input aria-label={`${index + 1}. kademe üst limiti`} className={inputClass} readOnly value="Sınırsız" />
                    : <input aria-label={`${index + 1}. kademe üst limiti`} className={inputClass} disabled={kademeSaving} min="0" onChange={(event) => updateKademe(index, 'ustLimitM3', event.target.value)} required step="0.001" type="number" value={kademe.ustLimitM3} />}</td>
                  <td className="py-2 pr-2"><input aria-label={`${index + 1}. kademe birim fiyatı`} className={inputClass} disabled={kademeSaving} min="0" onChange={(event) => updateKademe(index, 'birimFiyat', event.target.value)} required step="0.0001" type="number" value={kademe.birimFiyat} /></td>
                  <td className="py-2 text-right">{kademeler.length > 1 && <button aria-label={`${index + 1}. kademeyi sil`} className="rounded-lg p-2 text-red-600 hover:bg-red-50" disabled={kademeSaving} onClick={() => removeKademe(index)} type="button"><Trash2 className="size-4" /></button>}</td>
                </tr>
              })}</tbody>
            </table></div>
            <div className="mt-4 flex flex-wrap gap-2">
              <button className="rounded-xl border px-3 py-2 text-sm font-semibold hover:bg-zinc-50" disabled={kademeSaving || !canAddKademe} onClick={addKademe} type="button"><Plus className="mr-1 inline size-4" /> Kademe Ekle</button>
              <button className={primaryButtonClass} disabled={kademeSaving} type="submit"><Save className="size-4" /> {kademeSaving ? 'Kaydediliyor…' : 'Kaydet'}</button>
              <button className="rounded-xl border px-4 py-2.5 text-sm" disabled={kademeSaving} onClick={() => { setKademeEditor(null); setKademeError('') }} type="button">İptal</button>
            </div>
          </form> : <div className="mt-5 overflow-x-auto"><table className="w-full text-left text-sm"><thead className="text-xs uppercase text-zinc-500"><tr><th className="py-2">Alt Limit (m³)</th><th className="py-2">Üst Limit (m³)</th><th className="py-2">Birim Fiyat</th></tr></thead><tbody className="divide-y">{(tarife.kademeler || []).map((kademe) => <tr key={kademe.id}><td className="py-2">{kademe.altLimitM3}</td><td className="py-2">{kademe.ustLimitM3 ?? 'Sınırsız'}</td><td className="py-2">{kademe.birimFiyat} ₺</td></tr>)}{!tarife.kademeler?.length && <tr><td className="py-3 text-zinc-500" colSpan="3">Henüz kademe eklenmemiş.</td></tr>}</tbody></table></div>}
        </article>})}</div>
      ) : <div className={`${panelClass} text-center text-sm text-zinc-600`}>Henüz tarife tanımlanmamış.</div>}
    </div>
  )
}
