import { useCallback, useEffect, useMemo, useState } from 'react'
import { Pencil, Plus, Search, Trash2 } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import axiosClient, { aboneOnayla, aboneReddet, getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { useAuth } from '../context/useAuth.js'
import { dangerButtonClass, inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const aboneTypes = ['KONUT', 'TICARI', 'SANAYI']
const emptyAbone = { kullaniciId: '', aboneNo: '', adSoyad: '', tcNo: '', telefon: '', adres: '', aboneTipi: 'KONUT' }

function Field({ label, children, className = '' }) {
  return <label className={`block text-sm font-semibold text-[#3F3F46] ${className}`}>{label}{children}</label>
}

export default function AdminAboneler() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const isAdmin = user?.rol === 'ADMIN'
  const [aboneler, setAboneler] = useState([])
  const [kullanicilar, setKullanicilar] = useState([])
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('TUMU')
  const [kullaniciSearch, setKullaniciSearch] = useState('')
  const [aboneForm, setAboneForm] = useState(null)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  const fetchData = useCallback(async () => Promise.all([
    axiosClient.get('/aboneler'),
    axiosClient.get('/kullanicilar', { params: { rol: 'ABONE' } }),
  ]), [])

  const loadData = useCallback(async () => {
    setErrorMessage('')
    try {
      const [aboneResult, kullaniciResult] = await fetchData()
      setAboneler(aboneResult.data || [])
      setKullanicilar(kullaniciResult.data || [])
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Abone kayıtları yüklenemedi.'))
    } finally {
      setLoading(false)
    }
  }, [fetchData])

  useEffect(() => {
    let active = true
    fetchData()
      .then(([aboneResult, kullaniciResult]) => {
        if (!active) return
        setAboneler(aboneResult.data || [])
        setKullanicilar(kullaniciResult.data || [])
      })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Abone kayıtları yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [fetchData])

  const filteredAboneler = useMemo(() => {
    const query = search.trim().toLocaleLowerCase('tr-TR')
    return aboneler.filter((abone) => (
      (statusFilter === 'TUMU' || abone.durum === statusFilter)
      &&
      `${abone.aboneNo} ${abone.adSoyad} ${abone.tcNo} ${abone.kullaniciEmail} ${abone.telefon}`
        .toLocaleLowerCase('tr-TR')
        .includes(query)
    ))
  }, [aboneler, search, statusFilter])
  const bekleyenSayisi = aboneler.filter((abone) => abone.durum === 'BEKLIYOR').length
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

  async function removeRecord(type, id) {
    if (!window.confirm('Bu kayıt silinsin mi?')) return
    setErrorMessage(''); setSuccessMessage('')
    try {
      await axiosClient.delete(`/${type}/${id}`)
      setSuccessMessage('Kayıt silindi.')
      await loadData()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Kayıt silinemedi.')) }
  }

  async function approveApplication(id) {
    setErrorMessage(''); setSuccessMessage('')
    try {
      await aboneOnayla(id)
      setSuccessMessage('Abonelik başvurusu onaylandı.')
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Başvuru onaylanamadı.'))
    }
  }

  async function rejectApplication(id) {
    const redNedeni = window.prompt('Başvurunun red nedenini girin (en fazla 500 karakter):')
    if (redNedeni === null) return
    if (!redNedeni.trim()) {
      setErrorMessage('Red nedeni boş olamaz.')
      return
    }
    setErrorMessage(''); setSuccessMessage('')
    try {
      await aboneReddet(id, redNedeni.trim())
      setSuccessMessage('Abonelik başvurusu reddedildi.')
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Başvuru reddedilemedi.'))
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Abone Yönetimi" description="Abone kayıtlarını görüntüleyin, oluşturun ve güncelleyin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}
      <section className={panelClass}>
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <label className="relative flex-1 sm:max-w-md"><span className="sr-only">Abone No, Ad Soyad, T.C. No veya e-posta ile ara</span><Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400" /><input aria-label="Abone No, Ad Soyad, T.C. No veya e-posta ile ara" className={`${inputClass} mt-0 pl-10`} onChange={(event) => setSearch(event.target.value)} placeholder="Abone No, Ad Soyad, T.C. No veya e-posta ile ara" value={search} /></label>
          <button className={primaryButtonClass} onClick={() => { setKullaniciSearch(''); setAboneForm({ ...emptyAbone }) }} type="button"><Plus className="size-4" /> Yeni Abone Ekle</button>
        </div>
        <div aria-label="Abone durum filtreleri" className="mt-4 flex flex-wrap gap-2" role="group">
          {[
            { value: 'TUMU', label: 'Tümü' },
            { value: 'BEKLIYOR', label: 'Bekleyen Başvurular', count: bekleyenSayisi },
            { value: 'AKTIF', label: 'Aktif Aboneler' },
            { value: 'REDDEDILDI', label: 'Reddedilenler' },
          ].map((filter) => (
            <button
              aria-pressed={statusFilter === filter.value}
              className={`rounded-xl px-3 py-2 text-sm font-semibold ${statusFilter === filter.value ? 'bg-[#2D3139] text-white' : 'border text-[#3F3F46] hover:bg-[#FAF9F5]'}`}
              key={filter.value}
              onClick={() => setStatusFilter(filter.value)}
              type="button"
            >
              {filter.label}
              {filter.count !== undefined && <span className={`ml-2 inline-flex min-w-5 justify-center rounded-full px-1.5 py-0.5 text-xs ${statusFilter === filter.value ? 'bg-white/20 text-white' : 'bg-amber-100 text-amber-900'}`}>{filter.count}</span>}
            </button>
          ))}
        </div>
      </section>

      {aboneForm && (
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

      {loading ? <div className={`${panelClass} text-sm text-zinc-600`}>Kayıtlar yükleniyor…</div> : (
        <div className="overflow-x-auto rounded-2xl border border-zinc-200 bg-white shadow-sm">
          <table className="w-full min-w-[1050px] text-left text-sm">
            <thead className="bg-[#FAF9F5] text-xs uppercase text-[#3F3F46]">
              <tr>{['Abone No', 'Ad Soyad', 'T.C. Kimlik No', 'Kullanıcı', 'Tip', 'Durum', 'Telefon', 'İşlemler'].map((heading) => <th className="px-4 py-3" key={heading}>{heading}</th>)}</tr>
            </thead>
            <tbody className="divide-y">
              {filteredAboneler.map((abone) => (
                <tr key={abone.id}>
                  <td className="px-4 py-3 font-semibold">{abone.aboneNo}</td>
                  <td className="px-4 py-3">{abone.adSoyad}</td>
                  <td className="px-4 py-3">{abone.tcNo}</td>
                  <td className="px-4 py-3">{abone.kullaniciEmail} <span className="text-zinc-400">({abone.kullaniciId})</span></td>
                  <td className="px-4 py-3"><StatusBadge status={abone.aboneTipi} /></td>
                  <td className="px-4 py-3">
                    <StatusBadge status={abone.durum}>
                      {abone.durum === 'BEKLIYOR' ? 'ONAY BEKLİYOR' : abone.durum === 'REDDEDILDI' ? 'REDDEDİLDİ' : 'AKTİF'}
                    </StatusBadge>
                    {abone.redNedeni && <p className="mt-1 max-w-48 text-xs text-red-700">{abone.redNedeni}</p>}
                  </td>
                  <td className="px-4 py-3">{abone.telefon}</td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap gap-2">
                      {abone.durum === 'BEKLIYOR' ? (
                        <>
                          <button className={primaryButtonClass} onClick={() => approveApplication(abone.id)} type="button">Onayla</button>
                          <button className={dangerButtonClass} onClick={() => rejectApplication(abone.id)} type="button">Reddet</button>
                        </>
                      ) : abone.durum === 'AKTIF' ? (
                        <>
                          <button aria-label="Abone için sayaç ekle" className="inline-flex items-center gap-1 rounded-lg border px-2.5 py-2 text-xs font-semibold hover:bg-zinc-50" onClick={() => navigate(`/admin/sayaclar?aboneId=${encodeURIComponent(abone.id)}`)} type="button"><Plus className="size-3.5" /> Sayaç Ekle</button>
                          <button aria-label="Aboneyi düzenle" className="rounded-lg border p-2 hover:bg-zinc-50" onClick={() => setAboneForm({ ...abone, kullaniciId: String(abone.kullaniciId) })} type="button"><Pencil className="size-4" /></button>
                          {isAdmin && <button aria-label="Aboneyi sil" className={dangerButtonClass} onClick={() => removeRecord('aboneler', abone.id)} type="button"><Trash2 className="size-4" /></button>}
                        </>
                      ) : null}
                    </div>
                  </td>
                </tr>
              ))}
              {!filteredAboneler.length && <tr><td className="p-8 text-center text-zinc-500" colSpan="8">Abone kaydı bulunamadı.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
