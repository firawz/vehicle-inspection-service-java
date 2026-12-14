import { useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import type { Condition } from '../api/types'
import type { Point } from '../checklist'
import { parsePhotos, type PointDraft } from '../form/model'
import { CONDITION_LABEL, SCREEN } from '../labels'
import { fieldLabel, hint, input, textAction } from './ui'

const CONDITIONS: Condition[] = ['GOOD', 'MINOR_DAMAGE', 'MAJOR_DAMAGE', 'NOT_INSPECTABLE']

// Selected option: tinted surface, coloured border and text, filled dot. The dot and the label carry the
// value too, so colour is never the only signal.
const SELECTED: Record<Condition, { option: string; dot: string }> = {
  GOOD: { option: 'border-emerald-600 bg-emerald-50 text-emerald-800', dot: 'border-emerald-600' },
  MINOR_DAMAGE: { option: 'border-amber-500 bg-amber-50 text-amber-800', dot: 'border-amber-500' },
  MAJOR_DAMAGE: { option: 'border-red-600 bg-red-50 text-red-800', dot: 'border-red-600' },
  NOT_INSPECTABLE: { option: 'border-zinc-500 bg-zinc-100 text-zinc-800', dot: 'border-zinc-500' },
}

function optionClass(selected: Condition | null, disabled: boolean): string {
  const base =
    'flex min-h-11 flex-1 items-center gap-2 rounded-md border px-3 py-2 text-sm leading-tight transition-colors peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-blue-600'
  if (selected) return `${base} font-medium ${SELECTED[selected].option}`
  if (disabled) return `${base} border-zinc-200 bg-zinc-50 text-zinc-500`
  return `${base} border-zinc-300 bg-white text-zinc-700 peer-hover:border-zinc-400 peer-hover:bg-zinc-50`
}

function dotClass(selected: Condition | null): string {
  const base = 'size-4 shrink-0 rounded-full bg-white'
  return selected ? `${base} border-[5px] ${SELECTED[selected].dot}` : `${base} border border-zinc-400`
}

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
  const noteRef = useRef<HTMLTextAreaElement>(null)
  // Note and photo fields opened by hand on a row that does not need them. Typing in them also sets it,
  // so deleting the last character does not unmount the focused field.
  const [revealed, setRevealed] = useState(false)

  const conditionDisabled = readOnly || locked
  const hasErrors = errors.length > 0
  const hasText = draft.note.trim() !== '' || draft.photos.trim() !== ''
  const hasValue = draft.condition !== null || draft.note !== '' || draft.photos !== ''
  // Every condition except GOOD is a finding that usually needs a note or photo (R3 requires some).
  const needsDetail = draft.condition !== null && draft.condition !== 'GOOD'
  // An error on a point without condition asks for the condition (or comes with typed text, shown anyway),
  // so only errors on a point with a condition concern the note and photo fields.
  const errorOnFields = hasErrors && (draft.condition !== null || hasText)
  const showFields = !readOnly && (needsDetail || hasText || errorOnFields || locked || revealed)
  const canClear = !readOnly && !locked && hasValue
  const canReveal = !readOnly && !showFields

  const errorId = `err-items.${code}`
  const lockId = `lock-${code}`
  const noteId = `note-${code}`
  const noteHintId = `note-hint-${code}`
  const photosId = `photos-${code}`
  const photosHintId = `photos-hint-${code}`
  const photosRequiredId = `photos-required-${code}`
  const describedBy = [hasErrors ? errorId : null, locked ? lockId : null].filter(Boolean).join(' ') || undefined
  const invalid = hasErrors ? true : undefined
  const textInvalid = errorOnFields ? true : undefined
  const noteRequired = draft.condition === 'NOT_INSPECTABLE'
  const photosRequired = draft.condition === 'MAJOR_DAMAGE'
  const photoNames = readOnly ? parsePhotos(draft.photos) : []

  function reveal() {
    flushSync(() => setRevealed(true))
    noteRef.current?.focus()
  }

  function clear() {
    setRevealed(false)
    onClear(code)
  }

  return (
    <div
      className={`px-4 py-3 last:rounded-b-lg sm:px-5 ${hasErrors ? 'bg-red-50' : ''}`}
      data-locked={locked || undefined}
      data-invalid={invalid}
    >
      <div className="flex min-h-11 flex-wrap items-center gap-x-3">
        <span className="text-sm font-medium" id={`label-${code}`}>
          {point.label}
        </span>
        <span className="font-mono text-xs text-zinc-600">{code}</span>
        {(canReveal || canClear) && (
          <span className="-mr-2 ml-auto flex flex-wrap justify-end">
            {canReveal && (
              <button type="button" className={textAction} onClick={reveal} aria-label={`${SCREEN.addDetails}: ${point.label}`}>
                {SCREEN.addDetails}
              </button>
            )}
            {canClear && (
              <button type="button" className={textAction} onClick={clear} aria-label={`${SCREEN.clear}: ${point.label}`}>
                {SCREEN.clear}
              </button>
            )}
          </span>
        )}
      </div>

      <fieldset aria-describedby={describedBy} aria-invalid={invalid} className="mt-1 grid grid-cols-2 gap-2 md:grid-cols-4">
        <legend className="sr-only">
          {SCREEN.condition}: {point.label}
        </legend>
        {CONDITIONS.map((condition, index) => {
          const checked = draft.condition === condition
          return (
            <label key={condition} className="relative flex">
              <input
                type="radio"
                name={`cond-${code}`}
                id={index === 0 ? `field-items.${code}` : undefined}
                value={condition}
                checked={checked}
                disabled={conditionDisabled}
                onChange={() => onCondition(code, condition)}
                className="peer absolute inset-0 size-full cursor-pointer opacity-0 disabled:cursor-not-allowed"
              />
              <span className={optionClass(checked ? condition : null, conditionDisabled)}>
                <span aria-hidden="true" className={dotClass(checked ? condition : null)} />
                {CONDITION_LABEL[condition]}
              </span>
            </label>
          )
        })}
      </fieldset>

      {locked && (
        <p id={lockId} className="mt-3 rounded-md bg-zinc-100 px-3 py-2 text-sm text-zinc-700">
          {SCREEN.lockedReason}
        </p>
      )}

      {showFields && (
        <div className="mt-3 grid gap-3 sm:grid-cols-2">
          <div className="min-w-0 space-y-1.5">
            <div className="flex items-baseline justify-between gap-3">
              <label htmlFor={noteId} className={fieldLabel}>
                {SCREEN.note}
              </label>
              {noteRequired && (
                <span id={noteHintId} className={hint}>
                  {SCREEN.noteRequiredHint}
                </span>
              )}
            </div>
            <textarea
              ref={noteRef}
              id={noteId}
              className={`${input} min-h-16 resize-y`}
              rows={2}
              value={draft.note}
              aria-invalid={textInvalid}
              aria-describedby={[noteRequired ? noteHintId : null, describedBy].filter(Boolean).join(' ') || undefined}
              onChange={(event) => {
                setRevealed(true)
                onNote(code, event.target.value)
              }}
            />
          </div>
          {!locked && (
            <div className="min-w-0 space-y-1.5">
              <div className="flex items-baseline justify-between gap-3">
                <label htmlFor={photosId} className={fieldLabel}>
                  {SCREEN.photos}
                </label>
                {photosRequired && (
                  <span id={photosRequiredId} className={hint}>
                    {SCREEN.photosRequiredHint}
                  </span>
                )}
              </div>
              <input
                id={photosId}
                className={input}
                type="text"
                value={draft.photos}
                aria-invalid={textInvalid}
                aria-describedby={[photosRequired ? photosRequiredId : null, photosHintId, describedBy].filter(Boolean).join(' ')}
                onChange={(event) => {
                  setRevealed(true)
                  onPhotos(code, event.target.value)
                }}
              />
              <p id={photosHintId} className={hint}>
                {SCREEN.photosHint}
              </p>
            </div>
          )}
        </div>
      )}

      {readOnly && (draft.note.trim() !== '' || photoNames.length > 0) && (
        <dl className="mt-3 grid gap-x-6 gap-y-2 text-sm sm:grid-cols-2">
          {draft.note.trim() !== '' && (
            <div className="min-w-0">
              <dt className={hint}>{SCREEN.note}</dt>
              <dd className="break-words whitespace-pre-line text-zinc-900">{draft.note.trim()}</dd>
            </div>
          )}
          {photoNames.length > 0 && (
            <div className="min-w-0">
              <dt className={hint}>{SCREEN.photos}</dt>
              <dd className="font-mono text-xs break-words text-zinc-900">{photoNames.join(', ')}</dd>
            </div>
          )}
        </dl>
      )}

      {hasErrors && (
        <ul id={errorId} className="mt-2 space-y-0.5 text-sm font-medium text-red-700">
          {errors.map((message) => (
            <li key={message}>{message}</li>
          ))}
        </ul>
      )}
    </div>
  )
}
