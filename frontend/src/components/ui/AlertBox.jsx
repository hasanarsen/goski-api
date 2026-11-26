import { AlertCircle, CheckCircle2, Info } from 'lucide-react'

const variants = {
  error: {
    icon: AlertCircle,
    style: 'border-red-200 bg-red-50 text-red-800',
  },
  success: {
    icon: CheckCircle2,
    style: 'border-emerald-200 bg-emerald-50 text-emerald-800',
  },
  info: {
    icon: Info,
    style: 'border-amber-200 bg-amber-50 text-amber-900',
  },
}

export default function AlertBox({ variant = 'info', children, className = '' }) {
  const config = variants[variant] || variants.info
  const Icon = config.icon

  return (
    <div className={`flex items-start gap-3 rounded-xl border px-4 py-3 text-sm ${config.style} ${className}`} role="alert">
      <Icon aria-hidden="true" className="mt-0.5 size-4 shrink-0" />
      <div>{children}</div>
    </div>
  )
}
