import type { Status } from '../api/types'
import { STATUS_LABEL } from '../labels'

const TONE: Record<Status, string> = {
  DRAFT: 'bg-zinc-100 text-zinc-700 ring-zinc-200',
  SUBMITTED: 'bg-sky-50 text-sky-800 ring-sky-200',
  APPROVED: 'bg-emerald-50 text-emerald-800 ring-emerald-200',
  RECHECK: 'bg-amber-50 text-amber-800 ring-amber-200',
}

export function StatusBadge({ status }: { status: Status }) {
  return (
    <span
      className={`inline-flex items-center rounded-md px-2 py-0.5 text-xs font-medium whitespace-nowrap ring-1 ring-inset ${TONE[status]}`}
    >
      {STATUS_LABEL[status]}
    </span>
  )
}
