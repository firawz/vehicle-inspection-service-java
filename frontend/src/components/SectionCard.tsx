import type { ReactNode } from 'react'
import styles from './SectionCard.module.css'

interface Props {
  title: string
  filled: number
  total: number
  children: ReactNode
}

export function SectionCard({ title, filled, total, children }: Props) {
  return (
    <fieldset className={styles.section}>
      <legend className={styles.legend}>
        <span className={styles.title}>{title}</span>
        <span className={`${styles.count} mono`}>
          {filled}/{total}
        </span>
      </legend>
      {children}
    </fieldset>
  )
}
