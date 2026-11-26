import { useEffect, useState } from 'react'
import { Bell, CheckCheck, LoaderCircle } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import PushNotificationControl from '../components/PushNotificationControl.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'

const dateFormatter = new Intl.DateTimeFormat('tr-TR', {
  dateStyle: 'medium',
  timeStyle: 'short',
})
const unreadEvent = 'goski:unread-count-changed'

function formatDate(value) {
  return value ? dateFormatter.format(new Date(value)) : '—'
}

function notifyUnreadCount(unreadCount) {
  window.dispatchEvent(new CustomEvent(unreadEvent, { detail: { unreadCount } }))
}

export default function Bildirimler() {
  const [bildirimler, setBildirimler] = useState([])
  const [loading, setLoading] = useState(true)
  const [updatingId, setUpdatingId] = useState(null)
  const [markingAll, setMarkingAll] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  useEffect(() => {
    let active = true
    axiosClient
      .get('/bildirimler/benimkiler')
      .then(({ data }) => {
        if (active) setBildirimler(data || [])
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Bildirimler yüklenemedi.'))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  async function markAsRead(bildirim) {
    setUpdatingId(bildirim.id)
    setErrorMessage('')
    try {
      const { data } = await axiosClient.patch(`/bildirimler/${bildirim.id}/okundu`)
      const next = bildirimler.map((item) => (item.id === bildirim.id ? data : item))
      setBildirimler(next)
      notifyUnreadCount(next.filter((item) => !item.okundu).length)
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Bildirim okundu olarak işaretlenemedi.'))
    } finally {
      setUpdatingId(null)
    }
  }

  async function markAllAsRead() {
    setMarkingAll(true)
    setErrorMessage('')
    try {
      await axiosClient.patch('/bildirimler/tumunu-oku')
      const now = new Date().toISOString()
      setBildirimler((current) =>
        current.map((item) => (item.okundu ? item : { ...item, okundu: true, okunmaZamani: now })),
      )
      notifyUnreadCount(0)
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Bildirimler okundu olarak işaretlenemedi.'))
    } finally {
      setMarkingAll(false)
    }
  }

  const unreadCount = bildirimler.filter((item) => !item.okundu).length

  return (
    <div className="space-y-6">
      <PageHeader
        title="Bildirimler"
        description="Fatura, arıza ve duyurularla ilgili size gönderilen mesajlar."
        actions={
          <div className="flex flex-wrap items-start gap-2">
            <PushNotificationControl />
          <button
            className="inline-flex items-center justify-center gap-2 rounded-xl bg-[#2D3139] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#3F3F46] disabled:cursor-not-allowed disabled:opacity-50"
            disabled={!unreadCount || markingAll}
            onClick={markAllAsRead}
            type="button"
          >
            {markingAll
              ? <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
              : <CheckCheck aria-hidden="true" className="size-4" />}
            Tümünü Okundu İşaretle
          </button>
          </div>
        }
      />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-2xl border border-zinc-200 bg-white p-12 text-sm text-zinc-600">
          <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
          Bildirimler yükleniyor…
        </div>
      ) : bildirimler.length ? (
        <div className="space-y-3">
          {bildirimler.map((bildirim) => (
            <article
              key={bildirim.id}
              className={`relative overflow-hidden rounded-2xl border p-5 shadow-sm ${
                bildirim.okundu
                  ? 'border-zinc-200/80 bg-white'
                  : 'border-[#FFD45C]/50 bg-[#FFD45C]/[0.08]'
              }`}
            >
              {!bildirim.okundu && <span aria-hidden="true" className="absolute inset-y-0 left-0 w-1 bg-[#FFD45C]" />}
              <div className="flex flex-col gap-4 pl-2 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex gap-3">
                  <span className="mt-0.5 flex size-9 shrink-0 items-center justify-center rounded-xl bg-white text-[#3F3F46]">
                    <Bell aria-hidden="true" className="size-4" />
                  </span>
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h2 className="font-bold text-[#2D3139]">{bildirim.baslik}</h2>
                      <StatusBadge status={bildirim.tur} />
                      {!bildirim.okundu && <span className="text-[11px] font-semibold text-[#3F3F46]">Yeni</span>}
                    </div>
                    <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-zinc-600">{bildirim.mesaj}</p>
                    <p className="mt-3 text-xs text-zinc-500">
                      {formatDate(bildirim.olusturmaZamani)}
                      {bildirim.okundu && bildirim.okunmaZamani && ` · Okundu ${formatDate(bildirim.okunmaZamani)}`}
                    </p>
                  </div>
                </div>
                {!bildirim.okundu && (
                  <button
                    className="shrink-0 rounded-lg border border-zinc-300 bg-white px-3 py-2 text-xs font-semibold text-[#2D3139] transition hover:bg-zinc-50 disabled:opacity-60"
                    disabled={updatingId !== null}
                    onClick={() => markAsRead(bildirim)}
                    type="button"
                  >
                    {updatingId === bildirim.id ? 'Güncelleniyor…' : 'Okundu İşaretle'}
                  </button>
                )}
              </div>
            </article>
          ))}
        </div>
      ) : (
        <div className="rounded-2xl border border-dashed border-zinc-300 bg-white px-6 py-12 text-center">
          <span className="mx-auto flex size-12 items-center justify-center rounded-2xl bg-[#FFD45C]/25 text-[#2D3139]">
            <Bell aria-hidden="true" className="size-5" />
          </span>
          <p className="mt-4 text-sm text-zinc-600">Henüz bildiriminiz bulunmuyor.</p>
        </div>
      )}
    </div>
  )
}
