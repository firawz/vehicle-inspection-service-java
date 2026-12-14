import type { ReactNode } from 'react'
import type { Section } from '../api/types'
import { SCREEN } from '../labels'

interface Props {
  section: Section
  title: string
  filled: number
  total: number
  // Shows "Tandai semua Baik" (editable form with at least one empty, unlocked point in this section).
  canMarkGood: boolean
  onMarkGood: () => void
  children: ReactNode
}

export function SectionCard({ section, title, filled, total, canMarkGood, onMarkGood, children }: Props) {
  const headingId = `section-${section}`
  return (
    <section aria-labelledby={headingId} className="rounded-lg border border-zinc-200 bg-white shadow-xs">
      <div className="flex min-h-14 flex-wrap items-center justify-between gap-x-4 gap-y-2 border-b border-zinc-200 px-4 py-2 sm:px-5">
        <div className="flex items-baseline gap-2">
          <h2 id={headingId} className="text-base font-semibold tracking-tight">
            {title}
          </h2>
          <span className="text-sm text-zinc-600 tabular-nums">
            {filled}/{total}
          </span>
        </div>
        {canMarkGood && (
          <button
            type="button"
            onClick={onMarkGood}
            aria-label={`${SCREEN.markSectionGood}: ${title}`}
            className="inline-flex h-9 items-center gap-2 rounded-md border border-zinc-300 bg-white px-3 text-sm font-medium text-zinc-900 shadow-xs transition-colors hover:bg-zinc-50 active:bg-zinc-100"
          >
            <span aria-hidden="true" className="size-2 rounded-full bg-emerald-600" />
            {SCREEN.markSectionGood}
          </button>
        )}
      </div>
      <div className="divide-y divide-zinc-200">{children}</div>
    </section>
  )
}
