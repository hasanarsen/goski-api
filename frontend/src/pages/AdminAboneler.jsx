import { useCallback, useEffect, useMemo, useState } from 'react'
import { Pencil, Plus, Search, Trash2 } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { useAuth } from '../context/useAuth.js'
import { dangerButtonClass, inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const aboneTypes = ['KONUT', 'TICARI', 'SANAYI']
const meterStatuses = ['AKTIF', 'PASIF', 'ARIZALI']
const emptyAbone = { kullaniciId: '', aboneNo: '', adSoyad: '', tcNo: '', telefon: '', adres: '', aboneTipi: 'KONUT' }
const emptySayac = { aboneId: '', seriNo: '', konum: '', kurulumTarihi: '', durum: 'AKTIF' }

function Field({ label, children, className = '' }) {
  return <label className={`block text-sm font-semibold text-[#3F3F46] ${className}`}>{label}{children}</label>
}

export default function AdminAboneler() {
  const { user } = useAuth()
  const isAdmin = user?.rol === 'ADMIN'
  const [tab, setTab] = useState('aboneler')
  const [aboneler, setAboneler] = useState([])
  const [sayaclar, setSayaclar] = useState([])
  const [kullanicilar, setKullanicilar] = useState([])
  const [search, setSearch] = useState('')
  const [kullaniciSearch, setKullaniciSearch] = useState('')
  const [aboneForm, setAboneForm] = useState(null)
  const [sayacForm, setSayacForm] = useState(null)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  const fetchData = useCallback(async () => Promise.all([
    axiosClient.get('/aboneler'),
    axiosClient.get('/sayaclar'),
    axiosClient.get('/kullanicilar', { params: { rol: 'ABONE' } }),
  ]), [])

  const loadData = useCallback(async () => {
    setErrorMessage('')
    try {
      const [aboneResult, sayacResult, kullaniciResult] = await fetchData()
      setAboneler(aboneResult.data || [])
      setSayaclar(sayacResult.data || [])
      setKullanicilar(kullaniciResult.data || [])
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Abone ve sayaç kayıtları yüklenemedi.'))
    } finally {
      setLoading(false)
    }
  }, [fetchData])

  useEffect(() => {
    let active = true
    fetchData()
      .then(([aboneResult, sayacResult, kullaniciResult]) => {
        if (!active) return
        setAboneler(aboneResult.data || [])
        setSayaclar(sayacResult.data || [])
        setKullanicilar(kullaniciResult.data || [])
      })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Abone ve sayaç kayıtları yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [fetchData])

  const filteredAboneler = useMemo(() => {
    const query = search.trim().toLocaleLowerCase('tr-TR')
    return aboneler.filter((abone) => `${abone.aboneNo} ${abone.adSoyad} ${abone.tcNo} ${abone.telefon}`.toLocaleLowerCase('tr-TR').includes(query))
  }, [aboneler, search])
  const filteredSayaclar = useMemo(() => {
    const query = search.trim().toLocaleLowerCase('tr-TR')
    return sayaclar.filter((sayac) => `${sayac.seriNo} ${sayac.aboneNo} ${sayac.aboneAdSoyad} ${sayac.konum}`.toLocaleLowerCase('tr-TR').includes(query))
  }, [sayaclar, search])
  const filteredKullanicilar = useMemo(() => {
    const query = kullaniciSearch.trim().toLocaleLowerCase('tr-TR')
    return kullanicilar.filter((kullanici) => kullanici.email.toLocaleLowerCase('tr-TR').includes(query))
  }, [kullanicilar, kullaniciSearch])

  async function submitAbone(event) {
    event.preventDefault()
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    const payload = {
      kullaniciId: Number(aboneForm.kullaniciId),
      aboneNo: aboneForm.aboneNo.trim(),
      adSoyad: aboneForm.adSoyad.trim(),
      tcNo: aboneForm.tcNo.trim(),
      telefon: aboneForm.telefon.trim(),
      adres: aboneForm.adres.trim(),
      aboneTipi: aboneForm.aboneTipi,
    }
    try {
      if (aboneForm.id) await axiosClient.put(`/aboneler/${aboneForm.id}`, payload)
      else await axiosClient.post('/aboneler', payload)
      setAboneForm(null)
      setSuccessMessage(aboneForm.id ? 'Abone bilgileri güncellendi.' : 'Yeni abone oluşturuldu.')
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Abone kaydedilemedi.'))
    } finally { setSaving(false) }
  }

  async function submitSayac(event) {
    event.preventDefault()
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    const payload = {
      seriNo: sayacForm.seriNo.trim(),
      konum: sayacForm.konum.trim(),
      kurulumTarihi: sayacForm.kurulumTarihi,
      durum: sayacForm.durum,
    }
    try {
      if (sayacForm.id) await axiosClient.put(`/sayaclar/${sayacForm.id}`, payload)
      else await axiosClient.post('/sayaclar', { ...payload, aboneId: Number(sayacForm.aboneId) })
      setSayacForm(null)
      setSuccessMessage(sayacForm.id ? 'Sayaç bilgileri güncellendi.' : 'Yeni sayaç oluşturuldu.')
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Sayaç kaydedilemedi.'))
    } finally { setSaving(false) }
  }

  async function removeRecord(type, id) {
    if (!window.confirm('Bu kayıt silinsin mi?')) return
    setErrorMessage(''); setSuccessMessage('')
    try {
      await axiosClient.delete(`/${type}/${id}`)
      setSuccessMessage('Kayıt silindi.')
      await loadData()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Kayıt silinemedi.')) }
  }

  async function clearLeak(id) {
    setErrorMessage(''); setSuccessMessage('')
    try {
      await axiosClient.patch(`/sayaclar/${id}/kacak-temizle`)
      setSuccessMessage('Sayaç kaçak şüphesi temizlendi.')
      await loadData()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Kaçak şüphesi temizlenemedi.')) }
  }

  const tabs = [{ id: 'aboneler', label: 'Aboneler' }, { id: 'sayaclar', label: 'Sayaçlar' }]
  return (
    <div className="space-y-6">
      <PageHeader title="Abone ve Sayaç Yönetimi" description="Abonelik ve sayaç kayıtlarını görüntüleyin, oluşturun ve güncelleyin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}
      <div className="flex gap-2 border-b border-zinc-200">
        {tabs.map(({ id, label }) => <button key={id} className={`border-b-2 px-4 py-3 text-sm font-semibold ${tab === id ? 'border-[#FFD45C] text-[#2D3139]' : 'border-transparent text-zinc-500 hover:text-[#2D3139]'}`} onClick={() => { setTab(id); setSearch('') }} type="button">{label} ({id === 'aboneler' ? aboneler.length : sayaclar.length})</button>)}
      </div>
      <section className={panelClass}>
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <label className="relative flex-1 sm:max-w-md"><span className="sr-only">Kayıtlarda ara</span><Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400" /><input className={`${inputClass} mt-0 pl-10`} onChange={(event) => setSearch(event.target.value)} placeholder={tab === 'aboneler' ? 'Abone ara' : 'Sayaç ara'} value={search} /></label>
          <button className={primaryButtonClass} onClick={() => { setKullaniciSearch(''); tab === 'aboneler' ? setAboneForm({ ...emptyAbone }) : setSayacForm({ ...emptySayac, aboneId: aboneler[0]?.id || '' }) }} type="button"><Plus className="size-4" /> Yeni {tab === 'aboneler' ? 'Abone' : 'Sayaç'}</button>
        </div>
      </section>

      {aboneForm && tab === 'aboneler' && (
        <form className={`${panelClass} grid gap-4 sm:grid-cols-2`} onSubmit={submitAbone}>
          <h2 className="text-lg font-bold sm:col-span-2">{aboneForm.id ? 'Abone Düzenle' : 'Yeni Abone'}</h2>
          <Field label="Abone Kullanıcısı">
            <input aria-label="Kullanıcı e-postasında ara" className={inputClass} onChange={(event) => setKullaniciSearch(event.target.value)} placeholder="E-posta ile ara" value={kullaniciSearch} />
            <select className={inputClass} onChange={(event) => setAboneForm({ ...aboneForm, kullaniciId: event.target.value })} required value={aboneForm.kullaniciId}>
              <option value="">Kullanıcı seçin</option>
              {aboneForm.kullaniciId && !filteredKullanicilar.some((kullanici) => String(kullanici.id) === String(aboneForm.kullaniciId)) && <option value={aboneForm.kullaniciId}>{kullanicilar.find((kullanici) => String(kullanici.id) === String(aboneForm.kullaniciId))?.email || aboneForm.kullaniciEmail} (#{aboneForm.kullaniciId})</option>}
              {filteredKullanicilar.map((kullanici) => <option key={kullanici.id} value={kullanici.id}>{kullanici.email} (#{kullanici.id})</option>)}
            </select>
            {!kullanicilar.length && <span className="mt-1 block text-xs text-zinc-500">Aktif abone rolündeki kullanıcı bulunamadı.</span>}
          </Field>
          <Field label="Abone No"><input className={inputClass} maxLength="50" onChange={(e) => setAboneForm({ ...aboneForm, aboneNo: e.target.value })} required value={aboneForm.aboneNo} /></Field>
          <Field label="Ad Soyad"><input className={inputClass} maxLength="255" onChange={(e) => setAboneForm({ ...aboneForm, adSoyad: e.target.value })} required value={aboneForm.adSoyad} /></Field>
          <Field label="T.C. Kimlik No"><input className={inputClass} maxLength="11" minLength="11" pattern="[0-9]{11}" onChange={(e) => setAboneForm({ ...aboneForm, tcNo: e.target.value })} required value={aboneForm.tcNo} /></Field>
          <Field label="Telefon"><input className={inputClass} maxLength="30" onChange={(e) => setAboneForm({ ...aboneForm, telefon: e.target.value })} required value={aboneForm.telefon} /></Field>
          <Field label="Abone Tipi"><select className={inputClass} onChange={(e) => setAboneForm({ ...aboneForm, aboneTipi: e.target.value })} value={aboneForm.aboneTipi}>{aboneTypes.map((type) => <option key={type}>{type}</option>)}</select></Field>
          <Field className="sm:col-span-2" label="Adres"><textarea className={inputClass} onChange={(e) => setAboneForm({ ...aboneForm, adres: e.target.value })} required value={aboneForm.adres} /></Field>
          <div className="flex gap-2 sm:col-span-2"><button className={primaryButtonClass} disabled={saving} type="submit">{saving ? 'Kaydediliyor…' : 'Kaydet'}</button><button className="rounded-xl border px-4 py-2 text-sm" onClick={() => setAboneForm(null)} type="button">Vazgeç</button></div>
        </form>
      )}

      {sayacForm && tab === 'sayaclar' && (
        <form className={`${panelClass} grid gap-4 sm:grid-cols-2`} onSubmit={submitSayac}>
          <h2 className="text-lg font-bold sm:col-span-2">{sayacForm.id ? 'Sayaç Düzenle' : 'Yeni Sayaç'}</h2>
          {!sayacForm.id && <Field label="Abone"><select className={inputClass} onChange={(e) => setSayacForm({ ...sayacForm, aboneId: e.target.value })} required value={sayacForm.aboneId}><option value="">Abone seçin</option>{aboneler.map((abone) => <option key={abone.id} value={abone.id}>{abone.aboneNo} · {abone.adSoyad}</option>)}</select></Field>}
          <Field label="Seri No"><input className={inputClass} onChange={(e) => setSayacForm({ ...sayacForm, seriNo: e.target.value })} required value={sayacForm.seriNo} /></Field>
          <Field label="Konum"><input className={inputClass} onChange={(e) => setSayacForm({ ...sayacForm, konum: e.target.value })} required value={sayacForm.konum} /></Field>
          <Field label="Kurulum Tarihi"><input className={inputClass} onChange={(e) => setSayacForm({ ...sayacForm, kurulumTarihi: e.target.value })} required type="date" value={sayacForm.kurulumTarihi} /></Field>
          <Field label="Durum"><select className={inputClass} onChange={(e) => setSayacForm({ ...sayacForm, durum: e.target.value })} value={sayacForm.durum}>{meterStatuses.map((status) => <option key={status}>{status}</option>)}</select></Field>
          <div className="flex gap-2 sm:col-span-2"><button className={primaryButtonClass} disabled={saving || (!sayacForm.id && !aboneler.length)} type="submit">{saving ? 'Kaydediliyor…' : 'Kaydet'}</button><button className="rounded-xl border px-4 py-2 text-sm" onClick={() => setSayacForm(null)} type="button">Vazgeç</button></div>
        </form>
      )}

      {loading ? <div className={`${panelClass} text-sm text-zinc-600`}>Kayıtlar yükleniyor…</div> : tab === 'aboneler' ? (
        <div className="overflow-x-auto rounded-2xl border border-zinc-200 bg-white shadow-sm"><table className="w-full min-w-[850px] text-left text-sm"><thead className="bg-[#FAF9F5] text-xs uppercase text-[#3F3F46]"><tr>{['Abone No', 'Ad Soyad', 'T.C. Kimlik No', 'Kullanıcı', 'Tip', 'Telefon', 'İşlemler'].map((h) => <th className="px-4 py-3" key={h}>{h}</th>)}</tr></thead><tbody className="divide-y">{filteredAboneler.map((abone) => <tr key={abone.id}><td className="px-4 py-3 font-semibold">{abone.aboneNo}</td><td className="px-4 py-3">{abone.adSoyad}</td><td className="px-4 py-3">{abone.tcNo}</td><td className="px-4 py-3">{abone.kullaniciEmail} <span className="text-zinc-400">({abone.kullaniciId})</span></td><td className="px-4 py-3"><StatusBadge status={abone.aboneTipi} /></td><td className="px-4 py-3">{abone.telefon}</td><td className="px-4 py-3"><div className="flex gap-2"><button aria-label="Aboneyi düzenle" className="rounded-lg border p-2 hover:bg-zinc-50" onClick={() => setAboneForm({ ...abone, kullaniciId: String(abone.kullaniciId) })} type="button"><Pencil className="size-4" /></button>{isAdmin && <button aria-label="Aboneyi sil" className={dangerButtonClass} onClick={() => removeRecord('aboneler', abone.id)} type="button"><Trash2 className="size-4" /></button>}</div></td></tr>)}{!filteredAboneler.length && <tr><td className="p-8 text-center text-zinc-500" colSpan="7">Abone kaydı bulunamadı.</td></tr>}</tbody></table></div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-zinc-200 bg-white shadow-sm"><table className="w-full min-w-[900px] text-left text-sm"><thead className="bg-[#FAF9F5] text-xs uppercase text-[#3F3F46]"><tr>{['Seri No', 'Abone', 'Konum', 'Kurulum', 'Durum', 'Kaçak Şüphesi', 'İşlemler'].map((h) => <th className="px-4 py-3" key={h}>{h}</th>)}</tr></thead><tbody className="divide-y">{filteredSayaclar.map((sayac) => <tr key={sayac.id}><td className="px-4 py-3 font-semibold">{sayac.seriNo}</td><td className="px-4 py-3">{sayac.aboneNo} · {sayac.aboneAdSoyad}</td><td className="px-4 py-3">{sayac.konum}</td><td className="px-4 py-3">{sayac.kurulumTarihi}</td><td className="px-4 py-3"><StatusBadge status={sayac.durum} /></td><td className="px-4 py-3">{sayac.kacakSuphesi ? <StatusBadge status="KACAK" /> : <span className="text-zinc-500">Yok</span>}</td><td className="px-4 py-3"><div className="flex flex-wrap gap-2"><button aria-label="Sayacı düzenle" className="rounded-lg border p-2 hover:bg-zinc-50" onClick={() => setSayacForm({ ...sayac, kurulumTarihi: sayac.kurulumTarihi || '' })} type="button"><Pencil className="size-4" /></button>{sayac.kacakSuphesi && <button className={primaryButtonClass} onClick={() => clearLeak(sayac.id)} type="button">Kaçak Temizle</button>}{isAdmin && <button aria-label="Sayacı sil" className={dangerButtonClass} onClick={() => removeRecord('sayaclar', sayac.id)} type="button"><Trash2 className="size-4" /></button>}</div></td></tr>)}{!filteredSayaclar.length && <tr><td className="p-8 text-center text-zinc-500" colSpan="7">Sayaç kaydı bulunamadı.</td></tr>}</tbody></table></div>
      )}
    </div>
  )
}
