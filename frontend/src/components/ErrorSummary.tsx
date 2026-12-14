import type { FieldError } from '../api/types'
import { SCREEN } from '../labels'

export interface SummaryLink {
  id: string
  text: string
}

interface Props {
  fieldLinks: SummaryLink[]
  unmatched: FieldError[]
}

function focusField(id: string) {
  document.getElementById(id)?.focus()
}

// Two columns (read top to bottom) only when the list is long enough to need them.
function listClass(count: number): string {
  return `mt-2 gap-x-6 space-y-1 text-sm text-red-800 ${count > 3 ? 'md:columns-2' : ''}`
}

export function ErrorSummary({ fieldLinks, unmatched }: Props) {
  if (fieldLinks.length === 0 && unmatched.length === 0) return null
  return (
    <div role="alert" className="space-y-4 rounded-lg border border-red-200 bg-red-50 p-4">
      {fieldLinks.length > 0 && (
        <div>
          <h2 className="text-sm font-semibold text-red-900">{SCREEN.summaryTitle(fieldLinks.length)}</h2>
          <ul className={listClass(fieldLinks.length)}>
            {fieldLinks.map((link) => (
              <li key={link.id} className="break-inside-avoid break-words">
                <a
                  href={`#${link.id}`}
                  className="underline decoration-red-300 underline-offset-2 hover:text-red-950 hover:decoration-red-800"
                  onClick={(event) => {
                    event.preventDefault()
                    focusField(link.id)
                  }}
                >
                  {link.text}
                </a>
              </li>
            ))}
          </ul>
        </div>
      )}
      {unmatched.length > 0 && (
        <div>
          <h2 className="text-sm font-semibold text-red-900">{SCREEN.summaryOther}</h2>
          <ul className={listClass(unmatched.length)}>
            {unmatched.map((error, index) => (
              <li key={`${error.field}-${index}`} className="break-inside-avoid break-words">
                <span className="font-mono text-xs">{error.field}</span>: {error.reason}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  )
}
