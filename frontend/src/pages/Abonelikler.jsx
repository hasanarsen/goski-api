import { useEffect, useMemo, useState } from 'react'
import { LoaderCircle, Plus } from 'lucide-react'
import { Link } from 'react-router-dom'
import axiosClient, { basvuruYap, getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'

const filters = [
  { value: 'TUMU', label: 'Tümü' },
  { value: 'AKTIF', label: 'Aktif' },
  { value: 'BEKLIYOR', label: 'Onay Bekleyen' },
  { value: 'REDDEDILDI', label: 'Reddedilen' },
]

const emptyBasvuru = {
  adSoyad: '',
  tcNo: '',
  telefon: '',
  adres: '',
  aboneTipi: 'KONUT',
}

function statusLabel(status) {
  if (status === 'BEKLIYOR') return 'ONAY BEKLİYOR'
  if (status === 'REDDEDILDI') return 'REDDEDİLDİ'
  return 'AKTİF'
}

export default function Abonelikler() {
  const [aboneler, setAboneler] = useState([])
  const [filter, setFilter] = useState('TUMU')
  const [basvuruFormuAcik, setBasvuruFormuAcik] = useState(false)
  const [basvuru, setBasvuru] = useState({ ...emptyBasvuru })
  const [basvuruGonderiliyor, setBasvuruGonderiliyor] = useState(false)
  const [basvuruMesaji, setBasvuruMesaji] = useState('')
  const [basvuruHatasi, setBasvuruHatasi] = useState('')
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')

  useEffect(() => {
    let active = true
    axiosClient.get('/aboneler/me')
      .then(({ data }) => {
        if (active) setAboneler(data || [])
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Abonelik bilgileriniz yüklenemedi.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  const filteredAboneler = useMemo(
    () => filter === 'TUMU' ? aboneler : aboneler.filter((abone) => abone.durum === filter),
    [aboneler, filter],
  )

  async function handleBasvuru(event) {
    event.preventDefault()
    setBasvuruGonderiliyor(true)
    setBasvuruMesaji('')
    setBasvuruHatasi('')
    try {
      await basvuruYap({
        ...basvuru,
        adSoyad: basvuru.adSoyad.trim(),
        tcNo: basvuru.tcNo.trim(),
        telefon: basvuru.telefon.trim(),
        adres: basvuru.adres.trim(),
      })
      setBasvuruFormuAcik(false)
      setBasvuru({ ...emptyBasvuru })
      setBasvuruMesaji('Abonelik başvurunuz alındı. Başvuru sonucunu bu sayfadan takip edebilirsiniz.')
      try {
        const { data } = await axiosClient.get('/aboneler/me')
        setAboneler(data || [])
      } catch (error) {
        setBasvuruHatasi(
          `Başvurunuz alındı ancak abonelik listesi yenilenemedi: ${getErrorMessage(error, 'Lütfen sayfayı yenileyin.')}`,
        )
      }
    } catch (error) {
      setBasvuruHatasi(getErrorMessage(error, 'Abonelik başvurusu oluşturulamadı.'))
    } finally {
      setBasvuruGonderiliyor(false)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Abonelik Yönetimi"
        description="Aboneliklerinizi görüntüleyin ve yeni abonelik başvurusu oluşturun."
        actions={(
          <button
            className="inline-flex items-center gap-2 rounded-xl bg-[#2D3139] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#3F3F46]"
            onClick={() => {
              setBasvuruHatasi('')
              setBasvuruMesaji('')
              setBasvuruFormuAcik((open) => !open)
            }}
            type="button"
          >
            <Plus aria-hidden="true" className="size-4" />
            Yeni Abonelik Başvurusu
          </button>
        )}
      />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {basvuruMesaji && <AlertBox variant="success">{basvuruMesaji}</AlertBox>}
      {basvuruHatasi && <AlertBox variant="error">{basvuruHatasi}</AlertBox>}

      <section className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm sm:p-6">
        {basvuruFormuAcik && (
          <form className="grid gap-4 sm:grid-cols-2" onSubmit={handleBasvuru}>
            <label className="text-sm font-semibold text-[#3F3F46]">
              Ad Soyad
              <input
                className="mt-1.5 block w-full rounded-xl border border-zinc-200 px-3 py-2.5 text-sm font-normal"
                maxLength={255}
                onChange={(event) => setBasvuru({ ...basvuru, adSoyad: event.target.value })}
                required
                value={basvuru.adSoyad}
              />
            </label>
            <label className="text-sm font-semibold text-[#3F3F46]">
              T.C. Kimlik No
              <input
                className="mt-1.5 block w-full rounded-xl border border-zinc-200 px-3 py-2.5 text-sm font-normal"
                inputMode="numeric"
                maxLength={11}
                minLength={11}
                onChange={(event) => setBasvuru({ ...basvuru, tcNo: event.target.value })}
                pattern="[0-9]{11}"
                required
                value={basvuru.tcNo}
              />
            </label>
            <label className="text-sm font-semibold text-[#3F3F46]">
              Telefon
              <input
                className="mt-1.5 block w-full rounded-xl border border-zinc-200 px-3 py-2.5 text-sm font-normal"
                maxLength={30}
                onChange={(event) => setBasvuru({ ...basvuru, telefon: event.target.value })}
                required
                value={basvuru.telefon}
              />
            </label>
            <label className="text-sm font-semibold text-[#3F3F46]">
              Abone Tipi
              <select
                className="mt-1.5 block w-full rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm font-normal"
                onChange={(event) => setBasvuru({ ...basvuru, aboneTipi: event.target.value })}
                value={basvuru.aboneTipi}
              >
                {['KONUT', 'TICARI', 'SANAYI'].map((type) => <option key={type} value={type}>{type}</option>)}
              </select>
            </label>
            <label className="text-sm font-semibold text-[#3F3F46] sm:col-span-2">
              Adres
              <textarea
                className="mt-1.5 block min-h-24 w-full rounded-xl border border-zinc-200 px-3 py-2.5 text-sm font-normal"
                onChange={(event) => setBasvuru({ ...basvuru, adres: event.target.value })}
                required
                value={basvuru.adres}
              />
            </label>
            <div className="flex gap-2 sm:col-span-2">
              <button
                className="inline-flex items-center gap-2 rounded-xl bg-[#2D3139] px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60"
                disabled={basvuruGonderiliyor}
                type="submit"
              >
                {basvuruGonderiliyor && <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />}
                {basvuruGonderiliyor ? 'Gönderiliyor…' : 'Başvuru Gönder'}
              </button>
              <button
                className="rounded-xl border border-zinc-200 px-4 py-2.5 text-sm"
                onClick={() => setBasvuruFormuAcik(false)}
                type="button"
              >
                Vazgeç
              </button>
            </div>
          </form>
        )}

        <div className={`flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between ${basvuruFormuAcik ? 'mt-6 border-t border-zinc-100 pt-5' : ''}`}>
          <div>
            <h2 className="text-lg font-bold text-[#2D3139]">Aboneliklerim</h2>
            <p className="mt-1 text-sm text-zinc-600">Başvurularınızın durumunu buradan takip edin.</p>
          </div>
          <Link className="text-sm font-semibold text-[#3F3F46] underline decoration-[#FFD45C] decoration-2 underline-offset-4" to="/panel">
            Panele dön
          </Link>
        </div>

        <div aria-label="Abonelik durumuna göre filtrele" className="mt-5 flex flex-wrap gap-2" role="group">
          {filters.map(({ value, label }) => (
            <button
              key={value}
              aria-pressed={filter === value}
              className={`rounded-full border px-3.5 py-2 text-sm font-semibold transition ${
                filter === value
                  ? 'border-[#2D3139] bg-[#2D3139] text-white'
                  : 'border-zinc-200 bg-white text-zinc-600 hover:bg-zinc-50'
              }`}
              onClick={() => setFilter(value)}
              type="button"
            >
              {label}
              <span className="ml-1.5 opacity-75">
                {value === 'TUMU' ? aboneler.length : aboneler.filter((abone) => abone.durum === value).length}
              </span>
            </button>
          ))}
        </div>

        {loading ? (
          <div className="flex items-center gap-2 border-t border-zinc-100 py-6 text-sm text-zinc-600">
            <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
            Abonelikleriniz yükleniyor…
          </div>
        ) : filteredAboneler.length ? (
          <ul className="mt-4 divide-y border-t border-zinc-100">
            {filteredAboneler.map((item) => (
              <li className="flex flex-col gap-2 py-4 sm:flex-row sm:items-center sm:justify-between" key={item.id}>
                <div>
                  <p className="font-semibold text-[#2D3139]">{item.aboneNo} · {item.adSoyad}</p>
                  <p className="text-xs text-zinc-500">{item.aboneTipi}</p>
                  {item.durum === 'REDDEDILDI' && item.redNedeni && (
                    <p className="mt-1 text-sm text-red-700">Red nedeni: {item.redNedeni}</p>
                  )}
                </div>
                <StatusBadge status={item.durum}>{statusLabel(item.durum)}</StatusBadge>
              </li>
            ))}
          </ul>
        ) : (
          <p className="mt-4 border-t border-zinc-100 pt-5 text-sm text-zinc-600">
            {aboneler.length
              ? 'Bu durumda abonelik kaydınız bulunmuyor.'
              : 'Henüz aboneliğiniz yok. Yeni abonelik başvurusu oluşturabilirsiniz.'}
          </p>
        )}
      </section>
    </div>
  )
}
