export const inputClass = 'mt-1.5 block w-full rounded-xl border border-zinc-200 bg-white px-3 py-2.5 text-sm text-[#2D3139] outline-none focus:border-[#F5C23B] focus:ring-4 focus:ring-[#FFD45C]/25'
export const primaryButtonClass = 'inline-flex items-center justify-center gap-2 rounded-xl bg-[#FFD45C] px-4 py-2.5 text-sm font-bold text-[#2D3139] transition hover:bg-[#F5C23B] disabled:cursor-not-allowed disabled:opacity-60'
export const secondaryButtonClass = 'inline-flex items-center justify-center gap-2 rounded-xl bg-[#2D3139] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#3F3F46] disabled:cursor-not-allowed disabled:opacity-60'
export const dangerButtonClass = 'inline-flex items-center justify-center gap-2 rounded-xl border border-red-200 bg-white px-3 py-2 text-sm font-semibold text-red-700 transition hover:bg-red-50 disabled:opacity-60'
export const panelClass = 'rounded-2xl border border-zinc-200/80 bg-white p-5 shadow-sm sm:p-6'

export function formatDateTime(value) {
  if (!value) return '—'
  return new Intl.DateTimeFormat('tr-TR', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

export function localDateTimeToIso(value) {
  return value ? new Date(value).toISOString() : null
}
