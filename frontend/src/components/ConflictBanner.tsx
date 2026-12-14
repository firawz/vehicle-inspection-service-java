import { SCREEN } from '../labels'
import { buttonSecondary } from './ui'

interface Props {
  reloading: boolean
  onReload: () => void
}

export function ConflictBanner({ reloading, onReload }: Props) {
  return (
    <div
      role="alert"
      className="flex flex-col gap-3 rounded-lg border border-amber-300 bg-amber-50 p-4 sm:flex-row sm:items-center sm:justify-between"
    >
      <div className="min-w-0 space-y-1">
        <h2 className="text-sm font-semibold text-amber-900">{SCREEN.conflictTitle}</h2>
        <p className="text-sm text-amber-900">{SCREEN.conflictBody}</p>
      </div>
      <button type="button" className={buttonSecondary} onClick={onReload} disabled={reloading} aria-busy={reloading}>
        {SCREEN.conflictReload}
      </button>
    </div>
  )
}
