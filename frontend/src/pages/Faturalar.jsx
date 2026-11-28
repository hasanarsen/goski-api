import { useCallback, useEffect, useMemo, useState } from 'react'
import { CreditCard, Download, FileText, LoaderCircle, ReceiptText } from 'lucide-react'
import axiosClient, {
  downloadFaturaPdf,
  downloadFaturalarExcel,
  getErrorMessage,
} from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { useAuth } from '../context/useAuth.js'

const filters = ['TUMU', 'BEKLIYOR', 'GECIKMIS', 'ODENDI']
const currency = new Intl.NumberFormat('tr-TR', { style: 'currency', currency: 'TRY' })
const dateFormatter = new Intl.DateTimeFormat('tr-TR')

function formatDate(value) {
  return value ? dateFormatter.format(new Date(value)) : '—'
}

function SummaryCard({ label, value, icon: Icon }) {
  return (
    <article className="flex items-center justify-between gap-4 rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm">
      <div>
        <p className="text-sm font-medium text-[#3F3F46]">{label}</p>
        <p className="mt-2 text-2xl font-bold text-[#2D3139]">{value}</p>
      </div>
      <span className="flex size-10 items-center justify-center rounded-xl bg-[#FFD45C]/25 text-[#2D3139]">
        <Icon aria-hidden="true" className="size-5" />
      </span>
    </article>
  )
}

export default function Faturalar() {
  const { user } = useAuth()
  const isManagement = ['PERSONEL', 'ADMIN'].includes(user?.rol)
  const [faturalar, setFaturalar] = useState([])
  const [filter, setFilter] = useState('TUMU')
  const [loading, setLoading] = useState(true)
  const [payingId, setPayingId] = useState(null)
  const [downloadingPdfId, setDownloadingPdfId] = useState(null)
  const [downloadingExcel, setDownloadingExcel] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  const loadFaturalar = useCallback(async () => {
    const { data } = await axiosClient.get('/faturalar')
    setFaturalar(data || [])
  }, [])

  useEffect(() => {
    let active = true
    axiosClient
      .get('/faturalar')
      .then(({ data }) => {
        if (active) setFaturalar(data || [])
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Faturalar yüklenemedi.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [])

  const bekleyenBorc = useMemo(
    () =>
      faturalar
        .filter((fatura) => fatura.durum !== 'ODENDI')
        .reduce((sum, fatura) => sum + Number(fatura.tutar || 0), 0),
    [faturalar],
  )
  const gecikmisSayisi = faturalar.filter((fatura) => fatura.durum === 'GECIKMIS').length
  const odenenSayisi = faturalar.filter((fatura) => fatura.durum === 'ODENDI').length
  const filteredFaturalar = filter === 'TUMU'
    ? faturalar
    : faturalar.filter((fatura) => fatura.durum === filter)

  async function handlePay(fatura) {
    setPayingId(fatura.id)
    setErrorMessage('')
    setSuccessMessage('')
    try {
      const { data } = await axiosClient.post(`/faturalar/${fatura.id}/ode`)
      setSuccessMessage(
        `Fatura ödendi. Ödeme referans numaranız: ${data?.referansNo || 'oluşturulmadı'}`,
      )
      try {
        await loadFaturalar()
      } catch (error) {
        setErrorMessage(
          `Ödeme alındı ancak fatura listesi yenilenemedi: ${getErrorMessage(error, 'Lütfen sayfayı yenileyin.')}`,
        )
      }
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Fatura ödemesi gerçekleştirilemedi.'))
    } finally {
      setPayingId(null)
    }
  }

  async function handleDownloadPdf(faturaId) {
    setDownloadingPdfId(faturaId)
    setErrorMessage('')
    try {
      await downloadFaturaPdf(faturaId)
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Fatura PDF olarak indirilemedi.'))
    } finally {
      setDownloadingPdfId(null)
    }
  }

  async function handleDownloadExcel() {
    setDownloadingExcel(true)
    setErrorMessage('')
    try {
      await downloadFaturalarExcel(filter)
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Faturalar Excel olarak indirilemedi.'))
    } finally {
      setDownloadingExcel(false)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title={isManagement ? 'Tüm Faturalar' : 'Faturalarım'}
        description="Faturalarınızı görüntüleyin, durumlarını takip edin ve ödemenizi gerçekleştirin."
      />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}

      <div className="grid gap-4 sm:grid-cols-3">
        <SummaryCard label="Bekleyen toplam borç" value={currency.format(bekleyenBorc)} icon={CreditCard} />
        <SummaryCard label="Gecikmiş fatura" value={gecikmisSayisi} icon={ReceiptText} />
        <SummaryCard label="Ödenen fatura" value={odenenSayisi} icon={CreditCard} />
      </div>

      <section className="overflow-hidden rounded-2xl border border-zinc-200/80 bg-white shadow-sm">
        <div className="flex flex-col gap-3 border-b border-zinc-100 p-5 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="text-lg font-bold text-[#2D3139]">Fatura geçmişi</h2>
            <p className="mt-1 text-sm text-zinc-600">{filteredFaturalar.length} fatura listeleniyor</p>
          </div>
          <div className="flex flex-col gap-3 sm:flex-row sm:items-center">
            <label className="text-xs font-semibold text-[#3F3F46]">
              Durum
              <select
                className="ml-2 rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                onChange={(event) => setFilter(event.target.value)}
                value={filter}
              >
                {filters.map((value) => (
                  <option key={value} value={value}>{value === 'TUMU' ? 'Tümü' : value}</option>
                ))}
              </select>
            </label>
            <button
              className="inline-flex items-center justify-center gap-2 rounded-lg bg-[#2D3139] px-3 py-2.5 text-sm font-semibold text-white transition hover:bg-[#3F3F46] disabled:cursor-not-allowed disabled:opacity-60"
              disabled={downloadingExcel}
              onClick={handleDownloadExcel}
              type="button"
            >
              {downloadingExcel
                ? <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
                : <Download aria-hidden="true" className="size-4" />}
              Excel İndir
            </button>
          </div>
        </div>

        {loading ? (
          <div className="flex items-center justify-center gap-2 p-12 text-sm text-zinc-600">
            <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
            Faturalar yükleniyor…
          </div>
        ) : filteredFaturalar.length ? (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[1000px] text-left text-sm">
              <thead className="bg-[#FAF9F5] text-xs uppercase tracking-wide text-[#3F3F46]">
                <tr>
                  <th className="px-5 py-3 font-semibold">Dönem</th>
                  {isManagement && <th className="px-5 py-3 font-semibold">Abone No</th>}
                  <th className="px-5 py-3 font-semibold">Sayaç / Tarife</th>
                  <th className="px-5 py-3 font-semibold">Tüketim</th>
                  <th className="px-5 py-3 font-semibold">Tutar</th>
                  <th className="px-5 py-3 font-semibold">Son ödeme</th>
                  <th className="px-5 py-3 font-semibold">Durum</th>
                  <th className="px-5 py-3 font-semibold">Ödeme referansı</th>
                  <th className="px-5 py-3 font-semibold">İşlem</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-100">
                {filteredFaturalar.map((fatura) => (
                  <tr key={fatura.id} className="text-[#3F3F46]">
                    <td className="px-5 py-4">
                      <p className="font-semibold text-[#2D3139]">{formatDate(fatura.donemBaslangic)} – {formatDate(fatura.donemBitis)}</p>
                      {!isManagement && <p className="mt-1 text-xs text-zinc-500">Abone {fatura.aboneNo}</p>}
                    </td>
                    {isManagement && (
                      <td className="px-5 py-4 font-semibold text-[#2D3139]">{fatura.aboneNo || '—'}</td>
                    )}
                    <td className="px-5 py-4">
                      <p className="font-medium text-[#2D3139]">{fatura.sayacSeriNo || '—'}</p>
                      <p className="mt-1 text-xs text-zinc-500">{fatura.tarifeAdi || '—'}</p>
                    </td>
                    <td className="px-5 py-4">{Number(fatura.tuketimM3 || 0).toLocaleString('tr-TR')} m³</td>
                    <td className="px-5 py-4 font-semibold text-[#2D3139]">{currency.format(Number(fatura.tutar || 0))}</td>
                    <td className="px-5 py-4">{formatDate(fatura.sonOdemeTarihi)}</td>
                    <td className="px-5 py-4"><StatusBadge status={fatura.durum} /></td>
                    <td className="px-5 py-4 text-xs">
                      {fatura.durum === 'ODENDI'
                        ? (fatura.odemeler?.[0]?.referansNo || '—')
                        : '—'}
                    </td>
                    <td className="px-5 py-4">
                      <div className="flex items-center gap-2">
                        <button
                          className="inline-flex items-center gap-1.5 rounded-lg border border-zinc-200 px-2.5 py-2 text-xs font-semibold text-[#2D3139] transition hover:bg-[#FAF9F5] disabled:cursor-not-allowed disabled:opacity-60"
                          disabled={downloadingPdfId === fatura.id}
                          onClick={() => handleDownloadPdf(fatura.id)}
                          type="button"
                        >
                          {downloadingPdfId === fatura.id
                            ? <LoaderCircle aria-hidden="true" className="size-3.5 animate-spin" />
                            : <FileText aria-hidden="true" className="size-3.5" />}
                          PDF
                        </button>
                        {fatura.durum !== 'ODENDI' ? (
                          <button
                            className="inline-flex items-center gap-2 rounded-lg bg-[#2D3139] px-3 py-2 text-xs font-semibold text-white transition hover:bg-[#3F3F46] disabled:cursor-not-allowed disabled:opacity-60"
                            disabled={payingId === fatura.id}
                            onClick={() => handlePay(fatura)}
                            type="button"
                          >
                            {payingId === fatura.id && <LoaderCircle aria-hidden="true" className="size-3.5 animate-spin" />}
                            Öde
                          </button>
                        ) : <span className="text-xs text-zinc-400">Tamamlandı</span>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="px-6 py-12 text-center text-sm text-zinc-600">
            {faturalar.length ? 'Bu durumda fatura bulunmuyor.' : 'Henüz adınıza düzenlenmiş bir fatura bulunmuyor.'}
          </div>
        )}
      </section>
    </div>
  )
}
