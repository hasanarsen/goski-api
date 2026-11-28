import { useEffect, useState } from 'react'
import { LoaderCircle, Wrench } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'

const categories = ['KESINTI', 'KACAK', 'DUSUK_BASINC', 'SAYAC', 'DIGER']
const dateFormatter = new Intl.DateTimeFormat('tr-TR', {
  dateStyle: 'medium',
  timeStyle: 'short',
})

function formatDate(value) {
  return value ? dateFormatter.format(new Date(value)) : '—'
}

export default function Arizalar() {
  const [aboneler, setAboneler] = useState([])
  const [arizalar, setArizalar] = useState([])
  const [aboneId, setAboneId] = useState('')
  const [kategori, setKategori] = useState('KESINTI')
  const [baslik, setBaslik] = useState('')
  const [aciklama, setAciklama] = useState('')
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [formError, setFormError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  useEffect(() => {
    let active = true
    Promise.all([axiosClient.get('/aboneler/me'), axiosClient.get('/arizalar')])
      .then(([aboneResponse, arizaResponse]) => {
        if (!active) return
        const nextAboneler = (aboneResponse.data || []).filter((abone) => abone.durum === 'AKTIF')
        setAboneler(nextAboneler)
        setArizalar(arizaResponse.data || [])
        if (nextAboneler.length) setAboneId(String(nextAboneler[0].id))
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Abonelik ve arıza kayıtları yüklenemedi.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  async function handleSubmit(event) {
    event.preventDefault()
    setFormError('')
    setSuccessMessage('')
    setSubmitting(true)
    try {
      await axiosClient.post('/arizalar', {
        aboneId: Number(aboneId),
        kategori,
        baslik: baslik.trim(),
        aciklama: aciklama.trim(),
      })
      setBaslik('')
      setAciklama('')
      setSuccessMessage('Arıza bildiriminiz alındı ve kayıtlarınıza eklendi.')
      try {
        const { data } = await axiosClient.get('/arizalar')
        setArizalar(data || [])
      } catch (error) {
        setErrorMessage(
          `Arıza bildiriminiz oluşturuldu ancak liste yenilenemedi: ${getErrorMessage(error, 'Lütfen sayfayı yenileyin.')}`,
        )
      }
    } catch (error) {
      if (error?.response?.status === 429) {
        setFormError(getErrorMessage(error, 'Çok kısa sürede çok sayıda arıza bildirimi oluşturdunuz. Lütfen daha sonra tekrar deneyin.'))
      } else if (error?.response?.status === 400) {
        setFormError(getErrorMessage(error, 'Form bilgilerini kontrol edin; başlık, açıklama ve abonelik bilgileri zorunludur.'))
      } else {
        setFormError(getErrorMessage(error, 'Arıza bildirimi oluşturulamadı.'))
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader title="Arıza Bildirimi ve Takibi" description="Yeni bir arıza bildirimi oluşturun ve mevcut kayıtlarınızın durumunu izleyin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}

      <section className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm sm:p-6">
        <div className="mb-5">
          <h2 className="text-lg font-bold text-[#2D3139]">Yeni arıza bildirimi</h2>
          <p className="mt-1 text-sm text-zinc-600">Bildiriminiz ilgili idare personeline iletilecektir.</p>
        </div>
        {formError && <AlertBox variant="error" className="mb-5">{formError}</AlertBox>}
        {loading ? (
          <div className="flex items-center gap-2 py-5 text-sm text-zinc-600">
            <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
            Abonelikleriniz yükleniyor…
          </div>
        ) : aboneler.length ? (
          <form className="grid gap-4 md:grid-cols-2" onSubmit={handleSubmit}>
            <label className="text-sm font-semibold text-[#3F3F46]">
              Abonelik
              <select
                className="mt-2 block w-full rounded-xl border border-zinc-200 bg-white px-3 py-3 text-sm font-normal text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                onChange={(event) => setAboneId(event.target.value)}
                required
                value={aboneId}
              >
                {aboneler.map((abone) => (
                  <option key={abone.id} value={abone.id}>{abone.aboneNo} · {abone.aboneTipi}</option>
                ))}
              </select>
            </label>
            <label className="text-sm font-semibold text-[#3F3F46]">
              Kategori
              <select
                className="mt-2 block w-full rounded-xl border border-zinc-200 bg-white px-3 py-3 text-sm font-normal text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                onChange={(event) => setKategori(event.target.value)}
                value={kategori}
              >
                {categories.map((value) => <option key={value} value={value}>{value.replaceAll('_', ' ')}</option>)}
              </select>
            </label>
            <label className="text-sm font-semibold text-[#3F3F46] md:col-span-2">
              Başlık
              <input
                className="mt-2 block w-full rounded-xl border border-zinc-200 bg-white px-3 py-3 text-sm font-normal text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                maxLength={255}
                onChange={(event) => setBaslik(event.target.value)}
                required
                value={baslik}
              />
            </label>
            <label className="text-sm font-semibold text-[#3F3F46] md:col-span-2">
              Açıklama
              <textarea
                className="mt-2 block min-h-28 w-full resize-y rounded-xl border border-zinc-200 bg-white px-3 py-3 text-sm font-normal text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                maxLength={5000}
                onChange={(event) => setAciklama(event.target.value)}
                required
                value={aciklama}
              />
            </label>
            <div className="md:col-span-2">
              <button
                className="inline-flex items-center gap-2 rounded-xl bg-[#2D3139] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[#3F3F46] disabled:cursor-not-allowed disabled:opacity-60"
                disabled={submitting || !aboneId}
                type="submit"
              >
                {submitting && <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />}
                Bildirim Oluştur
              </button>
            </div>
          </form>
        ) : (
          <p className="rounded-xl bg-[#FAF9F5] p-4 text-sm text-zinc-600">
            Arıza bildirimi oluşturmak için adınıza aktif bir abonelik tanımlanmalıdır.
          </p>
        )}
      </section>

      <section>
        <div className="mb-4 flex items-center gap-2">
          <Wrench aria-hidden="true" className="size-5 text-[#3F3F46]" />
          <h2 className="text-lg font-bold text-[#2D3139]">Arıza taleplerim</h2>
        </div>
        {loading ? (
          <div className="rounded-2xl border border-zinc-200 bg-white p-8 text-sm text-zinc-600">Kayıtlar yükleniyor…</div>
        ) : arizalar.length ? (
          <div className="space-y-3">
            {arizalar.map((ariza) => (
              <article key={ariza.id} className="rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm">
                <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="font-bold text-[#2D3139]">{ariza.baslik}</h3>
                      <StatusBadge status={ariza.durum} />
                      <StatusBadge status={ariza.kategori} />
                    </div>
                    <p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-zinc-600">{ariza.aciklama}</p>
                  </div>
                  <span className="shrink-0 text-xs text-zinc-500">Abone {ariza.aboneNo}</span>
                </div>
                <dl className="mt-5 grid gap-3 border-t border-zinc-100 pt-4 text-xs sm:grid-cols-3">
                  <div>
                    <dt className="font-semibold text-[#3F3F46]">Atanan personel</dt>
                    <dd className="mt-1 text-zinc-600">{ariza.atananPersonelEmail || 'Henüz atanmadı'}</dd>
                  </div>
                  <div>
                    <dt className="font-semibold text-[#3F3F46]">Oluşturulma</dt>
                    <dd className="mt-1 text-zinc-600">{formatDate(ariza.olusturmaZamani)}</dd>
                  </div>
                  <div>
                    <dt className="font-semibold text-[#3F3F46]">Çözüm zamanı</dt>
                    <dd className="mt-1 text-zinc-600">{formatDate(ariza.cozumZamani)}</dd>
                  </div>
                </dl>
              </article>
            ))}
          </div>
        ) : (
          <div className="rounded-2xl border border-dashed border-zinc-300 bg-white px-6 py-10 text-center text-sm text-zinc-600">
            Henüz bir arıza bildiriminiz bulunmuyor.
          </div>
        )}
      </section>
    </div>
  )
}
