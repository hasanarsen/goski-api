import axios from 'axios'

const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080/api',
  headers: { 'Content-Type': 'application/json' },
})

axiosClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const requestUrl = error.config?.url || ''
    const requestMethod = error.config?.method?.toLowerCase()
    const isPublicAuthRequest = /\/auth\/(login|register)(?:[?#]|$)/.test(requestUrl)
    const isPublicAnnouncementRequest = requestMethod === 'get'
      && /\/duyurular(?:\/[^/?#]+)?(?:[?#]|$)/.test(requestUrl)

    if (error.response?.status === 401 && !isPublicAuthRequest && !isPublicAnnouncementRequest) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (window.location.pathname !== '/login' && window.location.pathname !== '/') {
        window.location.assign('/login')
      }
    }

    return Promise.reject(error)
  },
)

const fieldLabels = {
  email: 'E-posta',
  sifre: 'Şifre',
}

export function getErrorMessage(error, fallback = 'Bir hata oluştu. Lütfen tekrar deneyin.') {
  const data = error?.response?.data
  const fieldErrors = data?.fieldErrors
  const fieldMessages = fieldErrors
    ? Object.entries(fieldErrors).map(([field, message]) => {
        const label = fieldLabels[field] || field
        return `${label}: ${message}`
      })
    : []

  if (fieldMessages.length) {
    return fieldMessages.join(' ')
  }

  if (typeof data?.message === 'string' && data.message.trim()) {
    return data.message
  }

  return fallback
}

export default axiosClient
