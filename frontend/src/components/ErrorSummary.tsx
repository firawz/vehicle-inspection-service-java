import type { FieldError } from '../api/types'
import { SCREEN } from '../labels'
import styles from './ErrorSummary.module.css'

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

export function ErrorSummary({ fieldLinks, unmatched }: Props) {
  if (fieldLinks.length === 0 && unmatched.length === 0) return null
  return (
    <div role="alert" className={styles.summary}>
      {fieldLinks.length > 0 && (
        <>
          <h2 className={styles.title}>{SCREEN.summaryTitle(fieldLinks.length)}</h2>
          <ul className={styles.list}>
            {fieldLinks.map((link) => (
              <li key={link.id}>
                <a
                  href={`#${link.id}`}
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
        </>
      )}
      {unmatched.length > 0 && (
        <>
          <h2 className={styles.title}>{SCREEN.summaryOther}</h2>
          <ul className={styles.list}>
            {unmatched.map((error, index) => (
              <li key={`${error.field}-${index}`}>
                <span className="mono">{error.field}</span>: {error.reason}
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  )
}
