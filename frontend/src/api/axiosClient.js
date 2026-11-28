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

async function downloadFile(url, filename, params) {
  try {
    const { data, headers } = await axiosClient.get(url, {
      params,
      responseType: 'blob',
    })
    const blob = new Blob([data], { type: headers['content-type'] || 'application/octet-stream' })
    const objectUrl = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = objectUrl
    link.download = filename
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(objectUrl), 0)
  } catch (error) {
    if (error.response?.data instanceof Blob) {
      const errorText = await error.response.data.text()
      try {
        error.response.data = JSON.parse(errorText)
      } catch {
        error.response.data = { message: errorText }
      }
    }
    throw error
  }
}

export function downloadFaturaPdf(faturaId) {
  return downloadFile(`/faturalar/${faturaId}/pdf`, `goski-fatura-${faturaId}.pdf`)
}

export function downloadFaturalarExcel(durum) {
  return downloadFile(
    '/faturalar/excel',
    'goski-faturalar.xlsx',
    durum && durum !== 'TUMU' ? { durum } : undefined,
  )
}

export function downloadOkumaSablonu() {
  return downloadFile('/okumalar/toplu/sablon', 'goski-okuma-sablonu.csv')
}

export async function getKullanicilar(params) {
  const { data } = await axiosClient.get('/kullanicilar', { params })
  return data
}

export async function createKullanici(data) {
  const response = await axiosClient.post('/kullanicilar', data)
  return response.data
}

export async function updateKullaniciDurum(id, aktif) {
  const { data } = await axiosClient.patch(`/kullanicilar/${id}/durum`, { aktif })
  return data
}

export async function updateKullaniciRol(id, rol) {
  const { data } = await axiosClient.patch(`/kullanicilar/${id}/rol`, { rol })
  return data
}

export async function updateTarifeKademeleri(tarifeId, kademeler) {
  const { data } = await axiosClient.put(`/tarifeler/${tarifeId}/kademeler`, { kademeler })
  return data
}

export async function basvuruYap(data) {
  const response = await axiosClient.post('/aboneler/basvuru', data)
  return response.data
}

export async function aboneOnayla(id, data) {
  const response = await axiosClient.patch(`/aboneler/${id}/onayla`, data)
  return response.data
}

export async function aboneReddet(id, redNedeni) {
  const response = await axiosClient.patch(`/aboneler/${id}/reddet`, { redNedeni })
  return response.data
}

export default axiosClient
