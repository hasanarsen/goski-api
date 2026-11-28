import { useCallback, useEffect, useMemo, useState } from 'react'
import axiosClient from '../api/axiosClient.js'
import { AuthContext } from './authContext.js'

function readStoredUser() {
  try {
    const storedUser = localStorage.getItem('user')
    return storedUser ? JSON.parse(storedUser) : null
  } catch {
    localStorage.removeItem('user')
    return null
  }
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('token'))
  const [user, setUser] = useState(readStoredUser)
  const [loading, setLoading] = useState(() => Boolean(localStorage.getItem('token')))

  const clearSession = useCallback(() => {
    localStorage.removeItem('token')
    localStorage.removeItem('user')
    setToken(null)
    setUser(null)
    setLoading(false)
  }, [])

  const saveSession = useCallback((authResponse) => {
    const nextUser = {
      id: authResponse.userId,
      email: authResponse.email,
      rol: authResponse.rol,
    }
    localStorage.setItem('token', authResponse.token)
    localStorage.setItem('user', JSON.stringify(nextUser))
    setToken(authResponse.token)
    setUser(nextUser)
    setLoading(true)
  }, [])

  useEffect(() => {
    let active = true

    if (!token) return undefined

    axiosClient
      .get('/auth/me')
      .then(({ data }) => {
        if (!active) return
        const currentUser = { id: data.id, email: data.email, rol: data.rol }
        localStorage.setItem('user', JSON.stringify(currentUser))
        setUser(currentUser)
      })
      .catch(() => {
        if (active) clearSession()
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [token, clearSession])

  const login = useCallback(async (email, sifre) => {
    const { data } = await axiosClient.post('/auth/login', { email, sifre })
    saveSession(data)
    return data
  }, [saveSession])

  const register = useCallback(async (email, sifre) => {
    const { data } = await axiosClient.post('/auth/register', { email, sifre })
    saveSession(data)
    return data
  }, [saveSession])

  const logout = useCallback(() => {
    clearSession()
  }, [clearSession])

  const value = useMemo(
    () => ({ token, user, loading, login, register, logout }),
    [token, user, loading, login, register, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
