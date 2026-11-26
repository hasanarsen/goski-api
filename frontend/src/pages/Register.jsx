import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { LockKeyhole, Mail } from 'lucide-react'
import AlertBox from '../components/ui/AlertBox.jsx'
import { getErrorMessage } from '../api/axiosClient.js'
import { useAuth } from '../context/useAuth.js'
import { BrandMark } from './Login.jsx'

export default function Register() {
  const { register, user, loading } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [sifre, setSifre] = useState('')
  const [errorMessage, setErrorMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)

  if (loading) {
    return <div className="flex min-h-screen items-center justify-center text-sm text-zinc-600">Oturum kontrol ediliyor…</div>
  }
  if (user) {
    return <Navigate replace to={user.rol === 'ABONE' ? '/panel' : '/admin/dashboard'} />
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setErrorMessage('')
    if (sifre.length < 6) {
      setErrorMessage('Şifreniz en az 6 karakter olmalıdır.')
      return
    }

    setSubmitting(true)
    try {
      await register(email.trim(), sifre)
      navigate('/panel', { replace: true })
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Kayıt oluşturulurken bir hata oluştu.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-pattern flex min-h-screen items-center justify-center px-4 py-10">
      <section className="w-full max-w-md rounded-2xl border border-zinc-200/80 bg-white p-7 shadow-[0_20px_60px_-24px_rgba(45,49,57,0.2)] sm:p-9">
        <Link
          className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-[#3F3F46] transition hover:text-[#2D3139]"
          to="/"
        >
          ← Ana Sayfaya Dön
        </Link>
        <div className="mb-8 text-center">
          <BrandMark />
          <h1 className="mt-5 text-2xl font-bold tracking-tight text-[#2D3139]">Hesap oluşturun</h1>
          <p className="mt-2 text-sm text-zinc-600">GoSKİ Portal’a katılmak için bilgilerinizi girin.</p>
        </div>
        {errorMessage && <AlertBox variant="error" className="mb-5">{errorMessage}</AlertBox>}
        <form className="space-y-5" onSubmit={handleSubmit}>
          <label className="block text-sm font-semibold text-zinc-800">
            E-posta
            <span className="relative mt-2 block">
              <Mail aria-hidden="true" className="absolute left-3 top-1/2 size-[18px] -translate-y-1/2 text-zinc-400" />
              <input
                autoComplete="email"
                className="w-full rounded-xl border border-zinc-200 bg-white py-3 pl-10 pr-3 text-sm outline-none transition placeholder:text-zinc-400 focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                onChange={(event) => setEmail(event.target.value)}
                placeholder="ornek@eposta.com"
                required
                type="email"
                value={email}
              />
            </span>
          </label>
          <label className="block text-sm font-semibold text-zinc-800">
            Şifre
            <span className="relative mt-2 block">
              <LockKeyhole aria-hidden="true" className="absolute left-3 top-1/2 size-[18px] -translate-y-1/2 text-zinc-400" />
              <input
                autoComplete="new-password"
                className="w-full rounded-xl border border-zinc-200 bg-white py-3 pl-10 pr-3 text-sm outline-none transition placeholder:text-zinc-400 focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/20"
                minLength={6}
                onChange={(event) => setSifre(event.target.value)}
                placeholder="En az 6 karakter"
                required
                type="password"
                value={sifre}
              />
            </span>
          </label>
          <button
            className="flex w-full items-center justify-center rounded-xl bg-[#FFD45C] px-4 py-3 text-sm font-bold text-[#2D3139] transition hover:bg-[#F5C23B] disabled:cursor-not-allowed disabled:opacity-60"
            disabled={submitting}
            type="submit"
          >
            {submitting ? 'Hesap oluşturuluyor…' : 'Kayıt Ol'}
          </button>
        </form>
        <p className="mt-6 text-center text-sm text-zinc-600">
          Zaten hesabınız var mı?{' '}
          <Link className="font-semibold text-[#2D3139] underline decoration-[#FFD45C] decoration-2 underline-offset-4 hover:text-[#3F3F46]" to="/login">
            Giriş Yap
          </Link>
        </p>
      </section>
    </main>
  )
}
