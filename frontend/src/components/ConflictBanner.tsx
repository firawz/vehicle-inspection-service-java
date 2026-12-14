import { SCREEN } from '../labels'
import styles from './ConflictBanner.module.css'

interface Props {
  reloading: boolean
  onReload: () => void
}

export function ConflictBanner({ reloading, onReload }: Props) {
  return (
    <div role="alert" className={styles.banner}>
      <div>
        <h2 className={styles.title}>{SCREEN.conflictTitle}</h2>
        <p>{SCREEN.conflictBody}</p>
      </div>
      <button type="button" className="btn" onClick={onReload} disabled={reloading}>
        {SCREEN.conflictReload}
      </button>
    </div>
  )
}
