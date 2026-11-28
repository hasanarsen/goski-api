const statusStyles = {
  ODENDI: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  COZULDU: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  AKTIF: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PASIF: 'bg-red-50 text-red-700 ring-red-600/20',
  BEKLIYOR: 'bg-amber-50 text-amber-800 ring-amber-600/20',
  ATANDI: 'bg-amber-50 text-amber-800 ring-amber-600/20',
  BAKIM: 'bg-amber-50 text-amber-800 ring-amber-600/20',
  GECIKMIS: 'bg-red-50 text-red-700 ring-red-600/20',
  REDDEDILDI: 'bg-red-50 text-red-700 ring-red-600/20',
  KACAK: 'bg-red-50 text-red-700 ring-red-600/20',
  KESINTI: 'bg-red-50 text-red-700 ring-red-600/20',
  ARIZALI: 'bg-red-50 text-red-700 ring-red-600/20',
  GENEL: 'bg-zinc-100 text-zinc-700 ring-zinc-500/20',
  DIGER: 'bg-zinc-100 text-zinc-700 ring-zinc-500/20',
}

export default function StatusBadge({ status, children }) {
  const label = children ?? status ?? 'GENEL'
  const key = String(status ?? label).trim().toUpperCase()
  const style = statusStyles[key] || statusStyles.GENEL

  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${style}`}>
      {label}
    </span>
  )
}
