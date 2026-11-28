import { useCallback, useEffect, useMemo, useState } from 'react'
import { Pencil, Plus, Search, Trash2 } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { useAuth } from '../context/useAuth.js'
import { dangerButtonClass, inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const meterStatuses = ['AKTIF', 'PASIF', 'ARIZALI']
const emptySayac = { aboneId: '', seriNo: '', konum: '', kurulumTarihi: '', durum: 'AKTIF' }

function Field({ label, children }) {
  return <label className="block text-sm font-semibold text-[#3F3F46]">{label}{children}</label>
}

function AboneCombobox({ aboneler, value, onChange }) {
  const selectedAbone = aboneler.find((abone) => String(abone.id) === String(value))
  const [query, setQuery] = useState('')
  const [isOpen, setIsOpen] = useState(false)

  const normalizedQuery = query.trim().toLocaleLowerCase('tr-TR')
  const filteredAboneler = aboneler.filter((abone) => (
    `${abone.aboneNo} ${abone.adSoyad} ${abone.tcNo}`
      .toLocaleLowerCase('tr-TR')
      .includes(normalizedQuery)
  ))

  function chooseAbone(abone) {
    onChange(String(abone.id))
    setQuery(`${abone.aboneNo} · ${abone.adSoyad} · ${abone.tcNo}`)
    setIsOpen(false)
  }

  return (
    <div className="relative">
      <input
        aria-autocomplete="list"
        aria-controls="sayac-abone-secim-listesi"
        aria-expanded={isOpen}
        aria-label="Abone No, ad soyad veya T.C. kimlik numarası ile abone ara"
        autoComplete="off"
        className={inputClass}
        onChange={(event) => {
          setQuery(event.target.value)
          onChange('')
          setIsOpen(true)
        }}
        onFocus={() => setIsOpen(true)}
        onKeyDown={(event) => {
          if (event.key === 'Escape') setIsOpen(false)
          if (event.key === 'Enter' && isOpen && filteredAboneler.length === 1) {
            event.preventDefault()
            chooseAbone(filteredAboneler[0])
          }
        }}
        placeholder="Abone No, Ad Soyad veya T.C. No ile ara"
        role="combobox"
        value={query || (selectedAbone
          ? `${selectedAbone.aboneNo} · ${selectedAbone.adSoyad} · ${selectedAbone.tcNo}`
          : '')}
      />
      {isOpen && (
        <div
          className="absolute z-20 mt-1 max-h-56 w-full overflow-y-auto rounded-xl border border-zinc-200 bg-white p-1 shadow-lg"
          id="sayac-abone-secim-listesi"
          role="listbox"
        >
          {filteredAboneler.length ? filteredAboneler.map((abone) => (
            <button
              aria-selected={String(abone.id) === String(value)}
              className="block w-full rounded-lg px-3 py-2 text-left text-sm text-[#2D3139] hover:bg-[#FAF9F5]"
              key={abone.id}
              onClick={() => chooseAbone(abone)}
              role="option"
              type="button"
            >
              <span className="block font-semibold">{abone.aboneNo} · {abone.adSoyad}</span>
              <span className="text-xs text-zinc-500">T.C. No: {abone.tcNo}</span>
            </button>
          )) : (
            <p className="px-3 py-2 text-sm text-zinc-500">Eşleşen abone bulunamadı.</p>
          )}
        </div>
      )}
    </div>
  )
}

export default function AdminSayaclar() {
  const [searchParams] = useSearchParams()
  const requestedAboneId = searchParams.get('aboneId')
  const { user } = useAuth()
  const isAdmin = user?.rol === 'ADMIN'
  const [aboneler, setAboneler] = useState([])
  const [sayaclar, setSayaclar] = useState([])
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [sayacForm, setSayacForm] = useState(null)
  const [dismissedPrefillId, setDismissedPrefillId] = useState('')
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  const fetchData = useCallback(async () => Promise.all([
    axiosClient.get('/sayaclar'),
    axiosClient.get('/aboneler'),
  ]), [])

  const loadData = useCallback(async () => {
    setErrorMessage('')
    setLoading(true)
    try {
      const [sayacResult, aboneResult] = await fetchData()
      setSayaclar(sayacResult.data || [])
      setAboneler(aboneResult.data || [])
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Sayaç kayıtları yüklenemedi.'))
    } finally {
      setLoading(false)
    }
  }, [fetchData])

  useEffect(() => {
    let active = true
    fetchData()
      .then(([sayacResult, aboneResult]) => {
        if (!active) return
        setSayaclar(sayacResult.data || [])
        setAboneler(aboneResult.data || [])
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Sayaç kayıtları yüklenemedi.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [fetchData])

  const activeForm = sayacForm || (
    requestedAboneId && requestedAboneId !== dismissedPrefillId
      ? { ...emptySayac, aboneId: requestedAboneId }
      : null
  )
  const activeAboneler = useMemo(
    () => aboneler.filter((abone) => abone.durum === 'AKTIF'),
    [aboneler],
  )

  const filteredSayaclar = useMemo(() => {
    const query = search.trim().toLocaleLowerCase('tr-TR')
    return sayaclar.filter((sayac) => {
      const matchesSearch = `${sayac.seriNo} ${sayac.aboneNo} ${sayac.aboneAdSoyad}`
        .toLocaleLowerCase('tr-TR')
        .includes(query)
      const matchesStatus = !statusFilter
        || (statusFilter === 'KACAK' ? sayac.kacakSuphesi : sayac.durum === statusFilter)
      return matchesSearch && matchesStatus
    })
  }, [sayaclar, search, statusFilter])

  async function submitSayac(event) {
    event.preventDefault()
    if (!activeForm.id && !activeForm.aboneId) {
      setErrorMessage('Lütfen sayaç için bir abone seçin.')
      return
    }
    setSaving(true)
    setErrorMessage('')
    setSuccessMessage('')
    const payload = {
      seriNo: activeForm.seriNo.trim(),
      konum: activeForm.konum.trim(),
      kurulumTarihi: activeForm.kurulumTarihi,
      durum: activeForm.durum,
    }
    try {
      if (activeForm.id) await axiosClient.put(`/sayaclar/${activeForm.id}`, payload)
      else await axiosClient.post('/sayaclar', { ...payload, aboneId: Number(activeForm.aboneId) })
      setSuccessMessage(activeForm.id ? 'Sayaç bilgileri güncellendi.' : 'Yeni sayaç oluşturuldu.')
      setDismissedPrefillId(requestedAboneId || '')
      setSayacForm(null)
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Sayaç kaydedilemedi.'))
    } finally {
      setSaving(false)
    }
  }

  async function removeSayac(id) {
    if (!window.confirm('Bu kayıt silinsin mi?')) return
    setErrorMessage('')
    setSuccessMessage('')
    try {
      await axiosClient.delete(`/sayaclar/${id}`)
      setSuccessMessage('Sayaç kaydı silindi.')
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Sayaç kaydı silinemedi.'))
    }
  }

  async function clearLeak(id) {
    setErrorMessage('')
    setSuccessMessage('')
    try {
      await axiosClient.patch(`/sayaclar/${id}/kacak-temizle`)
      setSuccessMessage('Sayaç kaçak şüphesi temizlendi.')
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Kaçak şüphesi temizlenemedi.'))
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Sayaç Yönetimi" description="Sayaç kayıtlarını, çalışma durumlarını ve kaçak şüphelerini yönetin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}

      <section className={panelClass}>
        <div className="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
          <label className="relative flex-1 lg:max-w-md">
            <span className="sr-only">Seri No, Abone No veya Ad Soyad ile ara</span>
            <Search className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400" />
            <input
              aria-label="Seri No, Abone No veya Ad Soyad ile ara"
              className={`${inputClass} mt-0 pl-10`}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Seri No, Abone No veya Ad Soyad ile ara"
              value={search}
            />
          </label>
          <label className="text-sm font-semibold text-[#3F3F46]">
            Durum
            <select
              className={`${inputClass} mt-0 lg:min-w-48`}
              onChange={(event) => setStatusFilter(event.target.value)}
              value={statusFilter}
            >
              <option value="">Tümü</option>
              <option value="AKTIF">AKTİF</option>
              <option value="PASIF">PASİF</option>
              <option value="ARIZALI">ARIZALI</option>
              <option value="KACAK">Kaçak Şüpheli</option>
            </select>
          </label>
          <button className={primaryButtonClass} onClick={() => setSayacForm({ ...emptySayac })} type="button">
            <Plus className="size-4" /> Yeni Sayaç
          </button>
        </div>
      </section>

      {activeForm && (
        <form className={`${panelClass} grid gap-4 sm:grid-cols-2`} onSubmit={submitSayac}>
          <h2 className="text-lg font-bold sm:col-span-2">{activeForm.id ? 'Sayaç Düzenle' : 'Yeni Sayaç'}</h2>
          {!activeForm.id && (
            <Field label="Abone">
              <AboneCombobox
                aboneler={activeAboneler}
                onChange={(aboneId) => setSayacForm({ ...activeForm, aboneId })}
                value={activeForm.aboneId}
              />
            </Field>
          )}
          <Field label="Seri No"><input className={inputClass} onChange={(event) => setSayacForm({ ...activeForm, seriNo: event.target.value })} required value={activeForm.seriNo} /></Field>
          <Field label="Konum"><input className={inputClass} onChange={(event) => setSayacForm({ ...activeForm, konum: event.target.value })} required value={activeForm.konum} /></Field>
          <Field label="Kurulum Tarihi"><input className={inputClass} onChange={(event) => setSayacForm({ ...activeForm, kurulumTarihi: event.target.value })} required type="date" value={activeForm.kurulumTarihi || ''} /></Field>
          <Field label="Durum">
            <select className={inputClass} onChange={(event) => setSayacForm({ ...activeForm, durum: event.target.value })} value={activeForm.durum}>
              {meterStatuses.map((status) => <option key={status} value={status}>{status}</option>)}
            </select>
          </Field>
          <div className="flex gap-2 sm:col-span-2">
            <button className={primaryButtonClass} disabled={saving || (!activeForm.id && !activeAboneler.length)} type="submit">
              {saving ? 'Kaydediliyor…' : 'Kaydet'}
            </button>
            <button className="rounded-xl border px-4 py-2 text-sm" onClick={() => { setDismissedPrefillId(requestedAboneId || ''); setSayacForm(null) }} type="button">Vazgeç</button>
          </div>
        </form>
      )}

      {loading ? (
        <div className={`${panelClass} text-sm text-zinc-600`}>Kayıtlar yükleniyor…</div>
      ) : (
        <div className="overflow-x-auto rounded-2xl border border-zinc-200 bg-white shadow-sm">
          <table className="w-full min-w-[900px] text-left text-sm">
            <thead className="bg-[#FAF9F5] text-xs uppercase text-[#3F3F46]">
              <tr>{['Seri No', 'Abone', 'Konum', 'Kurulum', 'Durum', 'Kaçak Şüphesi', 'İşlemler'].map((heading) => <th className="px-4 py-3" key={heading}>{heading}</th>)}</tr>
            </thead>
            <tbody className="divide-y">
              {filteredSayaclar.map((sayac) => (
                <tr key={sayac.id}>
                  <td className="px-4 py-3 font-semibold">{sayac.seriNo}</td>
                  <td className="px-4 py-3">{sayac.aboneNo} · {sayac.aboneAdSoyad}</td>
                  <td className="px-4 py-3">{sayac.konum}</td>
                  <td className="px-4 py-3">{sayac.kurulumTarihi}</td>
                  <td className="px-4 py-3"><StatusBadge status={sayac.durum} /></td>
                  <td className="px-4 py-3">{sayac.kacakSuphesi ? <StatusBadge status="KACAK" /> : <span className="text-zinc-500">Yok</span>}</td>
                  <td className="px-4 py-3">
                    <div className="flex flex-wrap gap-2">
                      <button aria-label="Sayacı düzenle" className="rounded-lg border p-2 hover:bg-zinc-50" onClick={() => setSayacForm({ ...sayac, kurulumTarihi: sayac.kurulumTarihi || '' })} type="button">
                        <Pencil className="size-4" />
                      </button>
                      {sayac.kacakSuphesi && <button className={primaryButtonClass} onClick={() => clearLeak(sayac.id)} type="button">Kaçak Temizle</button>}
                      {isAdmin && <button aria-label="Sayacı sil" className={dangerButtonClass} onClick={() => removeSayac(sayac.id)} type="button"><Trash2 className="size-4" /></button>}
                    </div>
                  </td>
                </tr>
              ))}
              {!filteredSayaclar.length && <tr><td className="p-8 text-center text-zinc-500" colSpan="7">Sayaç kaydı bulunamadı.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
