import type { Status } from '../api/types'
import { STATUS_LABEL } from '../labels'
import styles from './StatusBadge.module.css'

export function StatusBadge({ status }: { status: Status }) {
  return (
    <span className={styles.badge} data-status={status}>
      {STATUS_LABEL[status]}
    </span>
  )
}
