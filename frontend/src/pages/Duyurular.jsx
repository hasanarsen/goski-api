import { useEffect, useMemo, useState } from 'react'
import { ArrowLeft, CalendarDays, LoaderCircle, Search } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'

const categories = ['TUMU', 'KESINTI', 'BAKIM', 'GENEL']
const dateFormatter = new Intl.DateTimeFormat('tr-TR', {
  dateStyle: 'medium',
  timeStyle: 'short',
})

function formatDate(value) {
  return value ? dateFormatter.format(new Date(value)) : 'Belirtilmedi'
}

function DuyuruKart({ duyuru }) {
  const summary = duyuru.icerik?.trim() || 'Duyuru içeriği bulunmuyor.'
  return (
    <article className="flex h-full flex-col rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:shadow-md">
      <div className="flex items-center justify-between gap-3">
        <StatusBadge status={duyuru.tur} />
        <span className="inline-flex items-center gap-1.5 text-xs text-zinc-500">
          <CalendarDays aria-hidden="true" className="size-3.5" />
          {formatDate(duyuru.baslangicZamani)}
        </span>
      </div>
      <h2 className="mt-4 text-lg font-bold leading-snug text-[#2D3139]">{duyuru.baslik}</h2>
      <p className="mt-3 flex-1 whitespace-pre-wrap text-sm leading-6 text-zinc-600">
        {summary.length > 220 ? `${summary.slice(0, 220).trimEnd()}…` : summary}
      </p>
      <Link
        className="mt-5 inline-flex w-fit items-center rounded-lg bg-[#2D3139] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#3F3F46]"
        to={`/duyurular/${duyuru.id}`}
      >
        Devamını Oku
      </Link>
    </article>
  )
}

export default function Duyurular() {
  const [duyurular, setDuyurular] = useState([])
  const [category, setCategory] = useState('TUMU')
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [errorMessage, setErrorMessage] = useState('')

  useEffect(() => {
    let active = true
    axiosClient
      .get('/duyurular')
      .then(({ data }) => {
        if (active) setDuyurular(data || [])
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Duyurular yüklenemedi.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  const filteredDuyurular = useMemo(() => {
    const query = search.trim().toLocaleLowerCase('tr-TR')
    return duyurular.filter((duyuru) => {
      const matchesCategory = category === 'TUMU' || duyuru.tur === category
      const matchesSearch = !query
        || `${duyuru.baslik || ''} ${duyuru.icerik || ''}`.toLocaleLowerCase('tr-TR').includes(query)
      return matchesCategory && matchesSearch
    })
  }, [category, duyurular, search])

  return (
    <div className="space-y-6">
      <PageHeader title="Duyuru & Haberler" description="Su hizmetleriyle ilgili güncel duyuru ve haberleri takip edin." />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      <div className="flex flex-col gap-3 rounded-2xl border border-zinc-200/80 bg-white p-4 shadow-sm sm:flex-row sm:items-center">
        <label className="relative flex-1">
          <span className="sr-only">Duyuru ara</span>
          <Search aria-hidden="true" className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400" />
          <input
            className="w-full rounded-xl border border-zinc-200 bg-white py-2.5 pl-10 pr-3 text-sm text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Duyurularda ara"
            type="search"
            value={search}
          />
        </label>
        <label className="text-xs font-semibold text-[#3F3F46]">
          Kategori
          <select
            className="ml-2 rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
            onChange={(event) => setCategory(event.target.value)}
            value={category}
          >
            {categories.map((value) => (
              <option key={value} value={value}>{value === 'TUMU' ? 'Tümü' : value}</option>
            ))}
          </select>
        </label>
      </div>
      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-zinc-200 bg-white p-12 text-sm text-zinc-600">
          <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
          Duyurular yükleniyor…
        </div>
      ) : filteredDuyurular.length ? (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          {filteredDuyurular.map((duyuru) => <DuyuruKart key={duyuru.id} duyuru={duyuru} />)}
        </div>
      ) : (
        <div className="rounded-2xl border border-dashed border-zinc-300 bg-white px-6 py-12 text-center text-sm text-zinc-600">
          Aramanızla eşleşen aktif duyuru bulunamadı.
        </div>
      )}
    </div>
  )
}

export function DuyuruDetay() {
  const { id } = useParams()
  const [result, setResult] = useState(null)

  useEffect(() => {
    let active = true
    axiosClient
      .get(`/duyurular/${id}`)
      .then(({ data }) => {
        if (active) setResult({ id, duyuru: data })
      })
      .catch((error) => {
        if (active) {
          setResult({
            id,
            errorMessage: getErrorMessage(error, 'Duyuru bilgisi yüklenemedi.'),
          })
        }
      })
    return () => {
      active = false
    }
  }, [id])

  const loading = result?.id !== id
  const duyuru = result?.id === id ? result.duyuru : null
  const errorMessage = result?.id === id ? result.errorMessage : ''

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <Link
        className="inline-flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-semibold text-[#3F3F46] transition hover:bg-zinc-100 hover:text-[#2D3139]"
        to="/duyurular"
      >
        <ArrowLeft aria-hidden="true" className="size-4" />
        Duyurulara Dön
      </Link>
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-zinc-200 bg-white p-12 text-sm text-zinc-600">
          <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
          Duyuru yükleniyor…
        </div>
      ) : duyuru ? (
        <article className="rounded-2xl border border-zinc-200/80 bg-white p-6 shadow-sm sm:p-10">
          <StatusBadge status={duyuru.tur} />
          <h1 className="mt-5 text-3xl font-bold leading-tight tracking-tight text-[#2D3139] sm:text-4xl">{duyuru.baslik}</h1>
          <div className="mt-5 flex flex-wrap gap-x-6 gap-y-2 border-b border-zinc-100 pb-5 text-xs text-zinc-500">
            <span>Yayınlayan: {duyuru.yayinlayanEmail || 'GoSKİ'}</span>
            <span>Başlangıç: {formatDate(duyuru.baslangicZamani)}</span>
            <span>Bitiş: {formatDate(duyuru.bitisZamani)}</span>
          </div>
          <div className="prose prose-zinc mt-7 max-w-none whitespace-pre-wrap text-[15px] leading-8 text-[#3F3F46]">
            {duyuru.icerik}
          </div>
        </article>
      ) : (
        <div className="rounded-2xl border border-zinc-200 bg-white p-8 text-center text-sm text-zinc-600">
          Duyuru bulunamadı.
        </div>
      )}
    </div>
  )
}
