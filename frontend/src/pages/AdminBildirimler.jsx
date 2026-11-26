import { useEffect, useState } from 'react'
import { Send } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import { inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const types = ['FATURA', 'ARIZA', 'DUYURU', 'GENEL']

export default function AdminBildirimler() {
  const [aboneler, setAboneler] = useState([])
  const [kullaniciId, setKullaniciId] = useState('')
  const [hedef, setHedef] = useState('toplu')
  const [baslik, setBaslik] = useState('')
  const [mesaj, setMesaj] = useState('')
  const [tur, setTur] = useState('GENEL')
  const [loading, setLoading] = useState(true)
  const [sending, setSending] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  useEffect(() => {
    let active = true
    axiosClient.get('/aboneler')
      .then(({ data }) => { if (active) setAboneler(data || []) })
      .catch((error) => { if (active) setErrorMessage(getErrorMessage(error, 'Abone listesi yüklenemedi.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  async function submit(event) {
    event.preventDefault()
    setSending(true); setErrorMessage(''); setSuccessMessage('')
    try {
      const { data } = await axiosClient.post('/bildirimler', {
        kullaniciId: hedef === 'toplu' ? null : Number(kullaniciId),
        baslik: baslik.trim(),
        mesaj: mesaj.trim(),
        tur,
      })
      setSuccessMessage(`${data?.length || 0} kullanıcıya bildirim oluşturuldu.`)
      setBaslik(''); setMesaj('')
    } catch (error) { setErrorMessage(getErrorMessage(error, 'Bildirim gönderilemedi.')) }
    finally { setSending(false) }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Bildirim Gönder" description="Tüm aktif kullanıcılara veya belirli bir kullanıcıya bildirim iletin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}
      <section className={`${panelClass} max-w-3xl`}>
        <form className="space-y-5" onSubmit={submit}>
          <fieldset className="grid gap-3 sm:grid-cols-2">
            <legend className="mb-2 text-sm font-semibold text-[#3F3F46]">Alıcı</legend>
            <label className={`flex cursor-pointer items-center gap-3 rounded-xl border p-4 ${hedef === 'toplu' ? 'border-[#FFD45C] bg-[#FFD45C]/20' : 'border-zinc-200'}`}><input checked={hedef === 'toplu'} name="hedef" onChange={() => { setHedef('toplu'); setKullaniciId('') }} type="radio" /><span className="text-sm font-semibold text-[#2D3139]">Tüm Aktif Kullanıcılara Gönder</span></label>
            <label className={`flex cursor-pointer items-center gap-3 rounded-xl border p-4 ${hedef === 'tekil' ? 'border-[#FFD45C] bg-[#FFD45C]/20' : 'border-zinc-200'}`}><input checked={hedef === 'tekil'} name="hedef" onChange={() => setHedef('tekil')} type="radio" /><span className="text-sm font-semibold text-[#2D3139]">Belirli Kullanıcıya Gönder</span></label>
          </fieldset>
          {hedef === 'tekil' && <div className="grid gap-4 sm:grid-cols-2">
            <label className="text-sm font-semibold text-[#3F3F46]">Kullanıcı ID<input className={inputClass} min="1" onChange={(e) => setKullaniciId(e.target.value)} required type="number" value={kullaniciId} /></label>
            <label className="text-sm font-semibold text-[#3F3F46]">Abone Yardımcı Seçicisi<select className={inputClass} onChange={(e) => setKullaniciId(e.target.value)} value={aboneler.some((abone) => String(abone.kullaniciId) === kullaniciId) ? kullaniciId : ''}><option value="">Abone seçin (isteğe bağlı)</option>{aboneler.map((abone) => <option key={abone.id} value={abone.kullaniciId}>{abone.aboneNo} · {abone.adSoyad} ({abone.kullaniciEmail})</option>)}</select>{loading && <span className="mt-1 block text-xs text-zinc-500">Aboneler yükleniyor…</span>}</label>
          </div>}
          <label className="block text-sm font-semibold text-[#3F3F46]">Başlık<input className={inputClass} maxLength="200" onChange={(e) => setBaslik(e.target.value)} required value={baslik} /></label>
          <label className="block text-sm font-semibold text-[#3F3F46]">Mesaj<textarea className={`${inputClass} min-h-32`} onChange={(e) => setMesaj(e.target.value)} required value={mesaj} /></label>
          <label className="block text-sm font-semibold text-[#3F3F46]">Bildirim Türü<select className={inputClass} onChange={(e) => setTur(e.target.value)} value={tur}>{types.map((value) => <option key={value}>{value}</option>)}</select></label>
          <button className={primaryButtonClass} disabled={sending || (hedef === 'tekil' && !kullaniciId)} type="submit"><Send className="size-4" />{sending ? 'Gönderiliyor…' : hedef === 'toplu' ? 'Tüm Aktif Kullanıcılara Gönder' : 'Belirli Kullanıcıya Gönder'}</button>
        </form>
      </section>
    </div>
  )
}
