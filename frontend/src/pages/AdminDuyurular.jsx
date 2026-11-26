import { useCallback, useEffect, useState } from 'react'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { dangerButtonClass, formatDateTime, inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const announcementTypes = ['KESINTI', 'BAKIM', 'GENEL']
const emptyForm = { baslik: '', icerik: '', tur: 'GENEL', baslangicZamani: '', bitisZamani: '', yayinda: true }

function toLocalDateTime(value) {
  if (!value) return ''
  const date = new Date(value)
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 16)
}

export default function AdminDuyurular() {
  const [duyurular, setDuyurular] = useState([])
  const [form, setForm] = useState(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const fetchDuyurular = useCallback(async () => {
    const { data } = await axiosClient.get('/duyurular/tumu')
    return data || []
  }, [])

  const loadDuyurular = useCallback(async () => {
    setErrorMessage('')
    try {
      setDuyurular(await fetchDuyurular())
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Duyurular yüklenemedi.')) }
    finally { setLoading(false) }
  }, [fetchDuyurular])
  useEffect(() => {
    let active = true
    fetchDuyurular()
      .then((data) => { if (active) setDuyurular(data) })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Duyurular yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [fetchDuyurular])

  function editDuyuru(duyuru) {
    setForm({
      ...duyuru,
      baslangicZamani: toLocalDateTime(duyuru.baslangicZamani),
      bitisZamani: toLocalDateTime(duyuru.bitisZamani),
    })
  }

  async function submit(event) {
    event.preventDefault()
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    const payload = {
      baslik: form.baslik.trim(),
      icerik: form.icerik.trim(),
      tur: form.tur,
      baslangicZamani: new Date(form.baslangicZamani).toISOString(),
      bitisZamani: form.bitisZamani ? new Date(form.bitisZamani).toISOString() : null,
      yayinda: Boolean(form.yayinda),
    }
    try {
      if (form.id) await axiosClient.put(`/duyurular/${form.id}`, payload)
      else await axiosClient.post('/duyurular', payload)
      setSuccessMessage(form.id ? 'Duyuru güncellendi.' : 'Duyuru oluşturuldu.')
      setForm(null)
      await loadDuyurular()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Duyuru kaydedilemedi.')) }
    finally { setSaving(false) }
  }

  async function remove(id) {
    if (!window.confirm('Bu duyuru silinsin mi?')) return
    setErrorMessage(''); setSuccessMessage('')
    try {
      await axiosClient.delete(`/duyurular/${id}`)
      setSuccessMessage('Duyuru silindi.')
      await loadDuyurular()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Duyuru silinemedi.')) }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Duyuru ve Haber Yönetimi" description="Yayındaki duyuruları ve taslakları oluşturun, düzenleyin veya silin." actions={<button className={primaryButtonClass} onClick={() => setForm({ ...emptyForm })} type="button"><Plus className="size-4" /> Yeni Duyuru</button>} />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}
      {form && <form className={`${panelClass} grid gap-4 md:grid-cols-2`} onSubmit={submit}>
        <h2 className="text-lg font-bold md:col-span-2">{form.id ? 'Duyuru Düzenle' : 'Yeni Duyuru'}</h2>
        <label className="text-sm font-semibold text-[#3F3F46]">Başlık<input className={inputClass} onChange={(e) => setForm({ ...form, baslik: e.target.value })} required value={form.baslik} /></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Tür<select className={inputClass} onChange={(e) => setForm({ ...form, tur: e.target.value })} value={form.tur}>{announcementTypes.map((type) => <option key={type}>{type}</option>)}</select></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Başlangıç Zamanı<input className={inputClass} onChange={(e) => setForm({ ...form, baslangicZamani: e.target.value })} required type="datetime-local" value={form.baslangicZamani} /></label>
        <label className="text-sm font-semibold text-[#3F3F46]">Bitiş Zamanı (isteğe bağlı)<input className={inputClass} onChange={(e) => setForm({ ...form, bitisZamani: e.target.value })} type="datetime-local" value={form.bitisZamani} /></label>
        <label className="text-sm font-semibold text-[#3F3F46] md:col-span-2">İçerik<textarea className={`${inputClass} min-h-32`} onChange={(e) => setForm({ ...form, icerik: e.target.value })} required value={form.icerik} /></label>
        <label className="flex items-center gap-2 text-sm font-semibold text-[#3F3F46] md:col-span-2"><input checked={Boolean(form.yayinda)} onChange={(e) => setForm({ ...form, yayinda: e.target.checked })} type="checkbox" /> Yayında</label>
        <div className="flex gap-2 md:col-span-2"><button className={primaryButtonClass} disabled={saving} type="submit">{saving ? 'Kaydediliyor…' : 'Kaydet'}</button><button className="rounded-xl border px-4 py-2 text-sm" onClick={() => setForm(null)} type="button">Vazgeç</button></div>
      </form>}
      {loading ? <div className={`${panelClass} text-sm text-zinc-600`}>Duyurular yükleniyor…</div> : duyurular.length ? (
        <div className="grid gap-4 lg:grid-cols-2">{duyurular.map((duyuru) => <article className={panelClass} key={duyuru.id}>
          <div className="flex flex-wrap items-center gap-2"><StatusBadge status={duyuru.tur} /><StatusBadge status={duyuru.yayinda ? 'AKTIF' : 'PASIF'}><>{duyuru.yayinda ? 'YAYINDA' : 'TASLAK'}</></StatusBadge></div>
          <h2 className="mt-4 text-lg font-bold text-[#2D3139]">{duyuru.baslik}</h2>
          <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-zinc-600">{duyuru.icerik}</p>
          <p className="mt-3 text-xs text-zinc-500">Başlangıç: {formatDateTime(duyuru.baslangicZamani)} · Bitiş: {formatDateTime(duyuru.bitisZamani)}</p>
          <div className="mt-4 flex gap-2 border-t border-zinc-100 pt-4"><button className="rounded-xl border px-3 py-2 text-sm font-semibold hover:bg-zinc-50" onClick={() => editDuyuru(duyuru)} type="button"><Pencil className="mr-1 inline size-4" />Düzenle</button><button className={dangerButtonClass} onClick={() => remove(duyuru.id)} type="button"><Trash2 className="size-4" />Sil</button></div>
        </article>)}</div>
      ) : <div className={`${panelClass} text-center text-sm text-zinc-600`}>Henüz duyuru bulunmuyor.</div>}
    </div>
  )
}
