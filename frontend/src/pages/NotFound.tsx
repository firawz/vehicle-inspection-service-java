import { Link } from 'react-router'
import { buttonPrimary } from '../components/ui'
import { SCREEN } from '../labels'

export function NotFound() {
  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col justify-center px-4 py-12">
      <div className="space-y-4 rounded-lg border border-zinc-200 bg-white p-6 shadow-xs">
        <h1 className="text-xl font-semibold tracking-tight text-balance">{SCREEN.notFoundTitle}</h1>
        <p className="text-sm text-zinc-600">{SCREEN.notFoundBody}</p>
        <Link to="/inspections/new" className={buttonPrimary}>
          {SCREEN.notFoundLink}
        </Link>
      </div>
    </main>
  )
}
