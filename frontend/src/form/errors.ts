import type { ApiError } from '../api/client'
import type { FieldError } from '../api/types'
import { POINTS } from '../checklist'
import type { FieldErrors } from './validate'

// Backend `field` values that have an input on the form.
const FORM_FIELDS: ReadonlySet<string> = new Set([
  'vehicle_id',
  'inspector_name',
  'has_key',
  ...POINTS.map((point) => `items.${point.point_code}`),
])

// Splits server errors into the ones shown under an input and the ones shown in the summary.
export function toFieldErrors(errors: FieldError[]): { byField: FieldErrors; unmatched: FieldError[] } {
  const byField: FieldErrors = {}
  const unmatched: FieldError[] = []
  for (const error of errors) {
    if (FORM_FIELDS.has(error.field)) (byField[error.field] ??= []).push(error.reason)
    else unmatched.push(error)
  }
  return { byField, unmatched }
}

export type ConflictKind = 'stale' | 'locked' | null

// 409 from PUT carries field 'version' (stale) or 'status' (not editable); 409 from E6 carries 'to'.
export function conflictKind(error: ApiError): ConflictKind {
  if (error.status !== 409) return null
  return error.errors.some((e) => e.field === 'version') ? 'stale' : 'locked'
}
