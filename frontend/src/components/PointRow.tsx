import type { Condition } from '../api/types'
import type { Point } from '../checklist'
import type { PointDraft } from '../form/model'
import { CONDITION_LABEL, SCREEN } from '../labels'
import styles from './PointRow.module.css'

const CONDITIONS: Condition[] = ['GOOD', 'MINOR_DAMAGE', 'MAJOR_DAMAGE', 'NOT_INSPECTABLE']

interface Props {
  point: Point
  draft: PointDraft
  // Whole form is read-only (status SUBMITTED or APPROVED).
  readOnly: boolean
  // ENGINE point while the key is off (R2): condition and photos are fixed, the note stays editable.
  locked: boolean
  errors: string[]
  onCondition: (code: string, value: Condition) => void
  onClear: (code: string) => void
  onNote: (code: string, value: string) => void
  onPhotos: (code: string, value: string) => void
}

export function PointRow({ point, draft, readOnly, locked, errors, onCondition, onClear, onNote, onPhotos }: Props) {
  const code = point.point_code
  const conditionDisabled = readOnly || locked
  const errorId = `err-items.${code}`
  const lockId = `lock-${code}`
  const describedBy = [errors.length > 0 ? errorId : null, locked ? lockId : null].filter(Boolean).join(' ') || undefined
  const invalid = errors.length > 0 ? true : undefined
  const noteId = `note-${code}`
  const photosId = `photos-${code}`
  const photosHintId = `photos-hint-${code}`
  const first = CONDITIONS[0]

  return (
    <div className={styles.row} data-locked={locked || undefined} data-invalid={invalid}>
      <div className={styles.head}>
        <span className={styles.label} id={`label-${code}`}>
          {point.label}
        </span>
        <span className={`${styles.code} mono`}>{code}</span>
        <button
          type="button"
          className={styles.clear}
          onClick={() => onClear(code)}
          disabled={conditionDisabled || draft.condition === null}
          aria-label={`${SCREEN.clear}: ${point.label}`}
        >
          {SCREEN.clear}
        </button>
      </div>

      <div className={styles.controls}>
        <fieldset className={styles.conditions} aria-describedby={describedBy} aria-invalid={invalid}>
          <legend className={styles.legend}>
            {SCREEN.condition}: {point.label}
          </legend>
          {CONDITIONS.map((condition) => (
            <label key={condition} className={styles.option} data-condition={condition}>
              <input
                type="radio"
                name={`cond-${code}`}
                id={condition === first ? `field-items.${code}` : undefined}
                value={condition}
                checked={draft.condition === condition}
                disabled={conditionDisabled}
                onChange={() => onCondition(code, condition)}
              />
              <span className={styles.optionText}>{CONDITION_LABEL[condition]}</span>
            </label>
          ))}
        </fieldset>

        {locked && (
          <p className={styles.lock} id={lockId}>
            {SCREEN.lockedReason}
          </p>
        )}

        <div className={styles.texts}>
          <div className={styles.text}>
            <label htmlFor={noteId} className={styles.fieldLabel}>
              {SCREEN.note}
            </label>
            <textarea
              id={noteId}
              className="input"
              rows={2}
              value={draft.note}
              disabled={readOnly}
              aria-invalid={invalid}
              aria-describedby={describedBy}
              onChange={(event) => onNote(code, event.target.value)}
            />
          </div>
          <div className={styles.text}>
            <label htmlFor={photosId} className={styles.fieldLabel}>
              {SCREEN.photos}
            </label>
            <input
              id={photosId}
              className="input"
              type="text"
              value={draft.photos}
              disabled={conditionDisabled}
              aria-invalid={invalid}
              aria-describedby={[photosHintId, describedBy].filter(Boolean).join(' ')}
              onChange={(event) => onPhotos(code, event.target.value)}
            />
            <span className={styles.hint} id={photosHintId}>
              {SCREEN.photosHint}
            </span>
          </div>
        </div>

        {errors.length > 0 && (
          <ul className="field-error" id={errorId}>
            {errors.map((message) => (
              <li key={message}>{message}</li>
            ))}
          </ul>
        )}
      </div>
    </div>
  )
}
