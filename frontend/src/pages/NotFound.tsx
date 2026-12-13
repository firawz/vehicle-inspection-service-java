import { Link } from 'react-router'
import { SCREEN } from '../labels'
import styles from './NotFound.module.css'

export function NotFound() {
  return (
    <main className={styles.page}>
      <h1 className={styles.title}>{SCREEN.notFoundTitle}</h1>
      <p>{SCREEN.notFoundBody}</p>
      <Link to="/inspections/new" className="btn btn-primary">
        {SCREEN.notFoundLink}
      </Link>
    </main>
  )
}
