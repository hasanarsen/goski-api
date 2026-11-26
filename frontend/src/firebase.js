import { getApp, getApps, initializeApp } from 'firebase/app'
import { getMessaging, isSupported, onMessage, getToken } from 'firebase/messaging'

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
}
const vapidKey = import.meta.env.VITE_FIREBASE_VAPID_KEY
const requiredConfig = Object.values(firebaseConfig).every((value) => typeof value === 'string' && value.trim())

let messagingPromise

async function getMessagingInstance() {
  if (!requiredConfig || !vapidKey || typeof window === 'undefined') {
    return null
  }
  if (!messagingPromise) {
    try {
      if (!(await isSupported())) return null
      const app = getApps().length ? getApp() : initializeApp(firebaseConfig)
      messagingPromise = Promise.resolve(getMessaging(app))
    } catch {
      messagingPromise = Promise.resolve(null)
    }
  }
  return messagingPromise
}

export function isPushConfigured() {
  return Boolean(requiredConfig && vapidKey)
}

export async function requestPushPermissionAndToken() {
  if (!isPushConfigured()
    || typeof window === 'undefined'
    || !('Notification' in window)
    || !('serviceWorker' in navigator)) {
    return null
  }

  const permission = Notification.permission === 'granted'
    ? 'granted'
    : await Notification.requestPermission()
  if (permission !== 'granted') return null

  const messaging = await getMessagingInstance()
  if (!messaging) return null

  const serviceWorkerConfig = new URLSearchParams(firebaseConfig).toString()
  const registration = await navigator.serviceWorker.register(
    `/firebase-messaging-sw.js?${serviceWorkerConfig}`,
  )
  return getToken(messaging, { vapidKey, serviceWorkerRegistration: registration })
}

export async function listenForegroundMessages(callback) {
  try {
    const messaging = await getMessagingInstance()
    if (!messaging) return () => {}
    return onMessage(messaging, callback)
  } catch {
    return () => {}
  }
}
