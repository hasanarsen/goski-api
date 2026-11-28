import { useCallback, useEffect, useState } from 'react'
import { Download, FileUp, Gauge, Plus, ReceiptText } from 'lucide-react'
import axiosClient, { downloadOkumaSablonu, getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { formatDateTime, inputClass, panelClass, primaryButtonClass, secondaryButtonClass } from './adminShared.js'

const sources = ['MANUEL', 'TOPLU', 'SIMULATOR']

export default function AdminOkumalar() {
  const [sayaclar, setSayaclar] = useState([])
  const [okumalar, setOkumalar] = useState([])
  const [sayacId, setSayacId] = useState('')
  const [degerM3, setDegerM3] = useState('')
  const [okumaZamani, setOkumaZamani] = useState('')
  const [kaynak, setKaynak] = useState('MANUEL')
  const [csvFile, setCsvFile] = useState(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const fetchData = useCallback(async () => Promise.all([
    axiosClient.get('/sayaclar'),
    axiosClient.get('/okumalar'),
  ]), [])

  const loadData = useCallback(async () => {
    setErrorMessage('')
    try {
      const [sayacResponse, okumaResponse] = await fetchData()
      setSayaclar(sayacResponse.data || [])
      setOkumalar(okumaResponse.data || [])
      setSayacId((current) => current || String(sayacResponse.data?.[0]?.id || ''))
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Sayaç ve okuma kayıtları yüklenemedi.'))
    } finally { setLoading(false) }
  }, [fetchData])

  useEffect(() => {
    let active = true
    fetchData()
      .then(([sayacResponse, okumaResponse]) => {
        if (!active) return
        setSayaclar(sayacResponse.data || [])
        setOkumalar(okumaResponse.data || [])
        setSayacId((current) => current || String(sayacResponse.data?.[0]?.id || ''))
      })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Sayaç ve okuma kayıtları yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [fetchData])

  async function createReading(event) {
    event.preventDefault()
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    try {
      await axiosClient.post('/okumalar', {
        sayacId: Number(sayacId),
        degerM3: Number(degerM3),
        okumaZamani: okumaZamani ? new Date(okumaZamani).toISOString() : null,
        kaynak,
      })
      setSuccessMessage('Sayaç okuması kaydedildi.')
      setDegerM3(''); setOkumaZamani('')
      await loadData()
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Okuma kaydedilemedi.')) }
    finally { setSaving(false) }
  }

  async function uploadCsv(event) {
    event.preventDefault()
    const form = event.currentTarget
    if (!csvFile) {
      setErrorMessage('Lütfen yüklenecek bir CSV dosyası seçin.')
      return
    }
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    const formData = new FormData()
    formData.append('file', csvFile)
    try {
      const { data } = await axiosClient.post('/okumalar/toplu', formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      setSuccessMessage(`${data?.length || 0} okuma kaydı CSV dosyasından yüklendi.`)
      setCsvFile(null)
      form.reset()
      await loadData()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'CSV yüklenemedi. Dosya biçimini ve satırları kontrol edin.'))
    } finally { setSaving(false) }
  }

  async function downloadTemplate() {
    setErrorMessage('')
    try {
      await downloadOkumaSablonu()
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Hazır okuma şablonu indirilemedi.'))
    }
  }

  async function createInvoice(bulk = false) {
    setSaving(true); setErrorMessage(''); setSuccessMessage('')
    try {
      if (bulk) {
        const { data } = await axiosClient.post('/faturalar/toplu-uret')
        setSuccessMessage(`${data.uretilenFaturaSayisi} sayaç için fatura üretildi.`)
      } else {
        await axiosClient.post(`/faturalar/olustur/${sayacId}`)
        setSuccessMessage('Seçili sayaç için fatura oluşturuldu.')
      }
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Fatura üretilemedi.')) }
    finally { setSaving(false) }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Sayaç Okuma ve Fatura Üretimi" description="Manuel veya toplu okuma kaydı oluşturun, faturaları üretin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}
      {loading ? <div className={`${panelClass} text-sm text-zinc-600`}>Sayaç ve okuma verileri yükleniyor…</div> : (
        <>
          <div className="grid gap-5 xl:grid-cols-2">
            <section className={panelClass}>
              <h2 className="text-lg font-bold text-[#2D3139]">Tekil Okuma Ekle</h2>
              <form className="mt-4 grid gap-4 sm:grid-cols-2" onSubmit={createReading}>
                <label className="text-sm font-semibold text-[#3F3F46] sm:col-span-2">Sayaç<select className={inputClass} onChange={(e) => setSayacId(e.target.value)} required value={sayacId}><option value="">Sayaç seçin</option>{sayaclar.map((sayac) => <option key={sayac.id} value={sayac.id}>{sayac.seriNo} · {sayac.aboneNo}</option>)}</select></label>
                <label className="text-sm font-semibold text-[#3F3F46]">Değer (m³)<input className={inputClass} min="0" onChange={(e) => setDegerM3(e.target.value)} required step="0.001" type="number" value={degerM3} /></label>
                <label className="text-sm font-semibold text-[#3F3F46]">Okuma Zamanı (isteğe bağlı)<input className={inputClass} onChange={(e) => setOkumaZamani(e.target.value)} type="datetime-local" value={okumaZamani} /></label>
                <label className="text-sm font-semibold text-[#3F3F46] sm:col-span-2">Kaynak<select className={inputClass} onChange={(e) => setKaynak(e.target.value)} value={kaynak}>{sources.map((value) => <option key={value}>{value}</option>)}</select></label>
                <button className={`${primaryButtonClass} sm:col-span-2`} disabled={saving || !sayacId} type="submit"><Plus className="size-4" /> Okuma Kaydet</button>
              </form>
            </section>

            <section className={panelClass}>
              <div className="flex items-start justify-between gap-3"><div><h2 className="text-lg font-bold text-[#2D3139]">Toplu CSV Yükleme</h2><p className="mt-1 text-sm text-zinc-600">Hazır şablonu indirip yalnızca yeniDegerM3 sütununu doldurarak yükleyin veya doğrudan seriNo,degerM3 biçiminde CSV hazırlayın. Eski sayacId,degerM3 biçimi de desteklenir.</p></div><FileUp className="size-5 shrink-0 text-[#3F3F46]" /></div>
              <button className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-[#2D3139] underline decoration-[#FFD45C] underline-offset-4 disabled:opacity-60" disabled={saving} onClick={downloadTemplate} type="button"><Download className="size-4" /> Hazır Okuma Şablonu İndir (.csv)</button>
              <form className="mt-4 space-y-3" onSubmit={uploadCsv}>
                <input accept=".csv,text/csv" className={`${inputClass} file:mr-3 file:rounded-lg file:border-0 file:bg-[#FFD45C] file:px-3 file:py-2 file:text-xs file:font-bold file:text-[#2D3139]`} onChange={(e) => setCsvFile(e.target.files?.[0] || null)} required type="file" />
                <button className={secondaryButtonClass} disabled={saving || !csvFile} type="submit">CSV Yükle</button>
              </form>
              <div className="mt-6 border-t border-zinc-100 pt-4">
                <h3 className="font-bold text-[#2D3139]">Fatura Üretimi</h3>
                <label className="mt-3 block text-sm font-semibold text-[#3F3F46]">Tekil fatura için sayaç<select className={inputClass} onChange={(e) => setSayacId(e.target.value)} value={sayacId}><option value="">Sayaç seçin</option>{sayaclar.map((sayac) => <option key={sayac.id} value={sayac.id}>{sayac.seriNo} · {sayac.aboneNo}</option>)}</select></label>
                <div className="mt-3 flex flex-wrap gap-2"><button className={primaryButtonClass} disabled={saving || !sayacId} onClick={() => createInvoice(false)} type="button"><ReceiptText className="size-4" /> Seçili Sayaç İçin Fatura Kes</button><button className={secondaryButtonClass} disabled={saving} onClick={() => createInvoice(true)} type="button"><Gauge className="size-4" /> Tüm Aktif Sayaçlar İçin Toplu Fatura Üret</button></div>
              </div>
            </section>
          </div>
          <section className="overflow-hidden rounded-2xl border border-zinc-200/80 bg-white shadow-sm">
            <div className="px-5 py-4"><h2 className="text-lg font-bold text-[#2D3139]">Son Okumalar</h2></div>
            <div className="overflow-x-auto"><table className="w-full min-w-[850px] text-left text-sm"><thead className="bg-[#FAF9F5] text-xs uppercase text-[#3F3F46]"><tr>{['Sayaç Seri No', 'Değer (m³)', 'Okuma Zamanı', 'Kaynak', 'Okuyan Personel', 'Kaçak Şüphesi'].map((h) => <th className="px-5 py-3" key={h}>{h}</th>)}</tr></thead><tbody className="divide-y divide-zinc-100">{okumalar.map((okuma) => <tr key={okuma.id}><td className="px-5 py-3 font-semibold">{okuma.sayacSeriNo}</td><td className="px-5 py-3">{okuma.degerM3}</td><td className="px-5 py-3">{formatDateTime(okuma.okumaZamani)}</td><td className="px-5 py-3"><StatusBadge status={okuma.kaynak} /></td><td className="px-5 py-3">{okuma.okuyanPersonelEmail || '—'}</td><td className="px-5 py-3">{okuma.sayacKacakSuphesi ? <StatusBadge status="KACAK" /> : '—'}</td></tr>)}{!okumalar.length && <tr><td className="px-5 py-8 text-center text-zinc-500" colSpan="6">Henüz okuma kaydı bulunmuyor.</td></tr>}</tbody></table></div>
          </section>
        </>
      )}
    </div>
  )
}
