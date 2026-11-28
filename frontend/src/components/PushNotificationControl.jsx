import { useCallback, useEffect, useState } from 'react'
import { BellRing, LoaderCircle } from 'lucide-react'
import axiosClient, { getErrorMessage } from '../api/axiosClient.js'
import { isPushConfigured, requestPushPermissionAndToken } from '../firebase.js'

export default function PushNotificationControl() {
  const [permission, setPermission] = useState(
    typeof Notification === 'undefined' ? 'unsupported' : Notification.permission,
  )
  const [registered, setRegistered] = useState(false)
  const [busy, setBusy] = useState(false)
  const [errorMessage, setErrorMessage] = useState('')

  const enablePush = useCallback(async () => {
    setBusy(true)
    setErrorMessage('')
    try {
      const token = await requestPushPermissionAndToken()
      setPermission(typeof Notification === 'undefined' ? 'unsupported' : Notification.permission)
      if (!token) {
        setRegistered(false)
        if (typeof Notification !== 'undefined' && Notification.permission === 'granted') {
          setErrorMessage('Anlık bildirim servisi bu tarayıcıda kullanılamıyor.')
        }
        return
      }
      await axiosClient.post('/bildirimler/fcm-token', { token })
      setRegistered(true)
    } catch (error) {
      setRegistered(false)
      setErrorMessage(getErrorMessage(error, 'Anlık bildirimler etkinleştirilemedi.'))
    } finally {
      setBusy(false)
    }
  }, [])

  useEffect(() => {
    if (typeof Notification === 'undefined'
      || Notification.permission !== 'granted'
      || !isPushConfigured()) {
      return undefined
    }

    const syncTimer = window.setTimeout(() => enablePush(), 0)
    return () => window.clearTimeout(syncTimer)
  }, [enablePush])

  if (!isPushConfigured() || permission === 'unsupported') {
    return <p className="text-xs text-zinc-500">Anlık bildirimler bu tarayıcıda yapılandırılmamış.</p>
  }

  return (
    <div className="flex flex-col items-start gap-1">
      <button
        className="inline-flex items-center justify-center gap-2 rounded-xl border border-zinc-300 bg-white px-4 py-2.5 text-sm font-semibold text-[#2D3139] transition hover:bg-zinc-50 disabled:cursor-not-allowed disabled:opacity-50"
        disabled={busy || permission === 'denied'}
        onClick={enablePush}
        type="button"
      >
        {busy
          ? <LoaderCircle aria-hidden="true" className="size-4 animate-spin" />
          : <BellRing aria-hidden="true" className="size-4" />}
        {permission === 'granted' && registered
          ? 'Anlık Bildirimler Açık'
          : permission === 'denied'
            ? 'Tarayıcı İzni Engellendi'
            : 'Anlık Bildirimleri Aç'}
      </button>
      {errorMessage && <span className="max-w-64 text-xs text-red-600">{errorMessage}</span>}
    </div>
  )
}
