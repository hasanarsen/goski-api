import { useEffect, useState } from 'react'
import { Eye, EyeOff, KeyRound, Search, UserPlus } from 'lucide-react'
import {
  createKullanici,
  getErrorMessage,
  getKullanicilar,
  updateKullaniciDurum,
  updateKullaniciRol,
} from '../api/axiosClient.js'
import AlertBox from '../components/ui/AlertBox.jsx'
import { PageHeader } from '../components/ui/PageHeader.jsx'
import StatusBadge from '../components/ui/StatusBadge.jsx'
import { useAuth } from '../context/useAuth.js'
import { formatDateTime, inputClass, panelClass, primaryButtonClass } from './adminShared.js'

const roles = ['PERSONEL', 'ADMIN']
const initialForm = { email: '', sifre: '', rol: 'PERSONEL' }
const passwordCharacters = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789'

function generateTemporaryPassword() {
  const randomValues = crypto.getRandomValues(new Uint8Array(10))
  return Array.from(randomValues, (value) => passwordCharacters[value % passwordCharacters.length]).join('')
}

export default function AdminPersoneller() {
  const { user } = useAuth()
  const [form, setForm] = useState(initialForm)
  const [showPassword, setShowPassword] = useState(false)
  const [kullanicilar, setKullanicilar] = useState([])
  const [selectedRole, setSelectedRole] = useState('')
  const [emailSearch, setEmailSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [changingUserId, setChangingUserId] = useState(null)
  const [refreshKey, setRefreshKey] = useState(0)
  const [errorMessage, setErrorMessage] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  useEffect(() => {
    let active = true
    const rolesToFetch = selectedRole ? [selectedRole] : roles
    Promise.all(rolesToFetch.map((rol) => getKullanicilar({
      rol,
      ...(emailSearch.trim() ? { q: emailSearch.trim() } : {}),
    })))
      .then((results) => {
        if (active) setKullanicilar(results.flat().filter((kullanici) => roles.includes(kullanici.rol)))
      })
      .catch((error) => {
        if (active) setErrorMessage(getErrorMessage(error, 'Kullanıcılar yüklenemedi.'))
      })
      .finally(() => { if (active) setLoading(false) })

    return () => { active = false }
  }, [emailSearch, refreshKey, selectedRole])

  async function submit(event) {
    event.preventDefault()
    setSaving(true)
    setErrorMessage('')
    setSuccessMessage('')
    try {
      await createKullanici({
        email: form.email.trim(),
        sifre: form.sifre,
        rol: form.rol,
      })
      setForm({ ...initialForm })
      setShowPassword(false)
      setSuccessMessage('Kullanıcı hesabı oluşturuldu.')
      setLoading(true)
      setRefreshKey((key) => key + 1)
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Kullanıcı hesabı oluşturulamadı.'))
    } finally {
      setSaving(false)
    }
  }

  async function changeRole(kullanici, rol) {
    setChangingUserId(kullanici.id)
    setErrorMessage('')
    setSuccessMessage('')
    try {
      await updateKullaniciRol(kullanici.id, rol)
      setSuccessMessage(`${kullanici.email} kullanıcısının rolü güncellendi.`)
      setLoading(true)
      setRefreshKey((key) => key + 1)
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Kullanıcı rolü güncellenemedi.'))
    } finally {
      setChangingUserId(null)
    }
  }

  async function toggleStatus(kullanici) {
    setChangingUserId(kullanici.id)
    setErrorMessage('')
    setSuccessMessage('')
    try {
      await updateKullaniciDurum(kullanici.id, !kullanici.aktif)
      setSuccessMessage(`${kullanici.email} hesabı ${kullanici.aktif ? 'pasife' : 'aktive'} alındı.`)
      setLoading(true)
      setRefreshKey((key) => key + 1)
    } catch (error) {
      setErrorMessage(getErrorMessage(error, 'Kullanıcı durumu güncellenemedi.'))
    } finally {
      setChangingUserId(null)
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Personel Yönetimi"
        description="Kurumsal personel hesaplarını, rollerini ve erişim durumlarını yönetin."
      />
      {errorMessage && <AlertBox variant="error">{errorMessage}</AlertBox>}
      {successMessage && <AlertBox variant="success">{successMessage}</AlertBox>}

      <section className={panelClass}>
        <div className="mb-5 flex items-center gap-3">
          <span className="flex size-10 items-center justify-center rounded-xl bg-[#FFD45C]/30 text-[#2D3139]">
            <UserPlus aria-hidden="true" className="size-5" />
          </span>
          <div>
            <h2 className="font-bold text-[#2D3139]">Yeni Personel / Admin Ekle</h2>
            <p className="mt-1 text-sm text-zinc-500">Yeni bir kurumsal GoSKİ hesabı oluşturun.</p>
          </div>
        </div>
        <form className="grid gap-4 md:grid-cols-2 xl:grid-cols-3" onSubmit={submit}>
          <label className="text-sm font-semibold text-[#3F3F46]">
            E-posta
            <input
              autoComplete="email"
              className={inputClass}
              onChange={(event) => setForm({ ...form, email: event.target.value })}
              required
              type="email"
              value={form.email}
            />
          </label>
          <label className="text-sm font-semibold text-[#3F3F46]">
            Şifre
            <span className="relative mt-1.5 block">
              <input
                autoComplete="new-password"
                className={`${inputClass} pr-20`}
                maxLength={100}
                minLength={6}
                onChange={(event) => setForm({ ...form, sifre: event.target.value })}
                required
                type={showPassword ? 'text' : 'password'}
                value={form.sifre}
              />
              <span className="absolute inset-y-0 right-1 flex items-center gap-0.5">
                <button
                  aria-label={showPassword ? 'Şifreyi gizle' : 'Şifreyi göster'}
                  className="rounded-lg p-2 text-zinc-500 hover:bg-zinc-100"
                  onClick={() => setShowPassword(!showPassword)}
                  title={showPassword ? 'Şifreyi gizle' : 'Şifreyi göster'}
                  type="button"
                >
                  {showPassword ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
                </button>
                <button
                  aria-label="10 karakterli geçici şifre üret"
                  className="rounded-lg p-2 text-zinc-500 hover:bg-zinc-100"
                  onClick={() => setForm({ ...form, sifre: generateTemporaryPassword() })}
                  title="Geçici şifre üret"
                  type="button"
                >
                  <KeyRound className="size-4" />
                </button>
              </span>
            </span>
          </label>
          <label className="text-sm font-semibold text-[#3F3F46]">
            Rol
            <select
              className={inputClass}
              onChange={(event) => setForm({ ...form, rol: event.target.value })}
              value={form.rol}
            >
              {roles.map((role) => <option key={role} value={role}>{role}</option>)}
            </select>
          </label>
          <div className="flex items-end md:col-span-2 xl:col-span-3">
            <button className={primaryButtonClass} disabled={saving} type="submit">
              {saving ? 'Kaydediliyor…' : 'Kaydet'}
            </button>
          </div>
        </form>
      </section>

      <section className={panelClass}>
        <div className="mb-5 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h2 className="font-bold text-[#2D3139]">Kurumsal Hesaplar</h2>
            <p className="mt-1 text-sm text-zinc-500">Personel ve yönetici hesaplarını yönetin.</p>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <label className="text-xs font-semibold text-zinc-600">
              Rol filtresi
              <select
                className={inputClass}
                onChange={(event) => {
                  setLoading(true)
                  setSelectedRole(event.target.value)
                }}
                value={selectedRole}
              >
                <option value="">Tümü (Personel &amp; Admin)</option>
                {roles.map((role) => <option key={role} value={role}>{role}</option>)}
              </select>
            </label>
            <label className="text-xs font-semibold text-zinc-600">
              E-posta ara
              <span className="relative mt-1.5 block">
                <Search aria-hidden="true" className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-zinc-400" />
                <input
                  className={`${inputClass} pl-9`}
                  onChange={(event) => {
                    setLoading(true)
                    setEmailSearch(event.target.value)
                  }}
                  placeholder="E-posta adresi"
                  type="search"
                  value={emailSearch}
                />
              </span>
            </label>
          </div>
        </div>
        {loading ? (
          <p className="py-8 text-center text-sm text-zinc-500">Personel hesapları yükleniyor…</p>
        ) : kullanicilar.length ? (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[760px] text-left text-sm">
              <thead>
                <tr className="border-b border-zinc-200 text-xs uppercase tracking-wide text-zinc-500">
                  <th className="px-3 py-3 font-semibold">E-posta</th>
                  <th className="px-3 py-3 font-semibold">Rol</th>
                  <th className="px-3 py-3 font-semibold">Durum</th>
                  <th className="px-3 py-3 font-semibold">Oluşturulma Tarihi</th>
                  <th className="px-3 py-3 font-semibold">İşlemler</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-zinc-100">
                {kullanicilar.map((kullanici) => {
                  const isSelf = kullanici.email.toLowerCase() === user?.email?.toLowerCase()
                  const isChanging = changingUserId === kullanici.id
                  return (
                    <tr className="align-middle" key={kullanici.id}>
                      <td className="px-3 py-3 font-medium text-[#2D3139]">
                        <span className="inline-flex flex-wrap items-center gap-2">
                          {kullanici.email}
                          {isSelf && <span className="rounded-full bg-[#FFD45C]/40 px-2 py-0.5 text-[11px] font-bold">Siz</span>}
                        </span>
                      </td>
                      <td className="px-3 py-3">
                        <select
                          aria-label={`${kullanici.email} rolü`}
                          className="rounded-lg border border-zinc-200 bg-white px-2 py-1.5 text-xs font-semibold text-[#2D3139] disabled:cursor-not-allowed disabled:bg-zinc-100"
                          disabled={isSelf || isChanging}
                          onChange={(event) => changeRole(kullanici, event.target.value)}
                          value={kullanici.rol}
                        >
                          {roles.map((role) => <option key={role} value={role}>{role}</option>)}
                        </select>
                      </td>
                      <td className="px-3 py-3">
                        <StatusBadge status={kullanici.aktif ? 'AKTIF' : 'PASIF'}>
                          <>{kullanici.aktif ? 'AKTİF' : 'PASİF'}</>
                        </StatusBadge>
                      </td>
                      <td className="whitespace-nowrap px-3 py-3 text-zinc-600">
                        {formatDateTime(kullanici.olusturmaTarihi)}
                      </td>
                      <td className="px-3 py-3">
                        <button
                          className={`rounded-lg border px-3 py-1.5 text-xs font-semibold transition disabled:cursor-not-allowed disabled:opacity-50 ${
                            kullanici.aktif
                              ? 'border-red-200 text-red-700 hover:bg-red-50'
                              : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                          }`}
                          disabled={isSelf || isChanging}
                          onClick={() => toggleStatus(kullanici)}
                          type="button"
                        >
                          {isChanging ? 'Güncelleniyor…' : kullanici.aktif ? 'Pasife Al' : 'Aktif Et'}
                        </button>
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <p className="py-8 text-center text-sm text-zinc-500">Filtrelerle eşleşen kurumsal hesap bulunamadı.</p>
        )}
      </section>
    </div>
  )
}
