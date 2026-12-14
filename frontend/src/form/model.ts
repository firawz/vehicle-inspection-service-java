import type { Condition, Inspection, Item, Section } from '../api/types'
import { ENGINE_CODES, POINTS, POINTS_BY_SECTION } from '../checklist'

// One checklist point as typed on screen. `photos` is the raw comma-separated text of the input.
export interface PointDraft {
  condition: Condition | null
  note: string
  photos: string
}

export interface FormState {
  vehicleId: number | null
  inspectorName: string
  hasKey: boolean
  // All 14 point codes are always present.
  points: Record<string, PointDraft>
  // ENGINE points as they were before the key was switched off, restored when it comes back (R2).
  engineBeforeKeyOff: Record<string, PointDraft> | null
}

export type FormAction =
  | { type: 'vehicle'; vehicleId: number }
  | { type: 'inspectorName'; value: string }
  | { type: 'hasKey'; value: boolean }
  | { type: 'condition'; code: string; value: Condition }
  | { type: 'clear'; code: string }
  // Sets GOOD on the empty, editable points of one section; filled points keep their condition.
  | { type: 'markSectionGood'; section: Section }
  | { type: 'note'; code: string; value: string }
  | { type: 'photos'; code: string; value: string }
  | { type: 'reset'; state: FormState }

export const KEY_MISSING_NOTE = 'Kunci tidak tersedia'

const EMPTY_POINT: PointDraft = { condition: null, note: '', photos: '' }

function emptyPoints(): Record<string, PointDraft> {
  return Object.fromEntries(POINTS.map((point) => [point.point_code, EMPTY_POINT]))
}

export function emptyForm(): FormState {
  return { vehicleId: null, inspectorName: '', hasKey: true, points: emptyPoints(), engineBeforeKeyOff: null }
}

export function fromInspection(inspection: Inspection): FormState {
  const points = emptyPoints()
  for (const item of inspection.items) {
    points[item.point_code] = { condition: item.condition, note: item.note ?? '', photos: item.photo_refs.join(', ') }
  }
  return {
    vehicleId: inspection.vehicle_id,
    inspectorName: inspection.inspector_name,
    hasKey: inspection.has_key,
    points,
    engineBeforeKeyOff: null,
  }
}

export function isEngineLocked(state: FormState, code: string): boolean {
  return !state.hasKey && ENGINE_CODES.includes(code)
}

// Point codes of a section that "Tandai semua Baik" would fill.
export function emptyEditableCodes(state: FormState, section: Section): string[] {
  return POINTS_BY_SECTION[section]
    .map((point) => point.point_code)
    .filter((code) => state.points[code]!.condition === null && !isEngineLocked(state, code))
}

function setPoint(state: FormState, code: string, patch: Partial<PointDraft>): FormState {
  return { ...state, points: { ...state.points, [code]: { ...state.points[code]!, ...patch } } }
}

function switchKey(state: FormState, hasKey: boolean): FormState {
  if (state.hasKey === hasKey) return state
  const points = { ...state.points }
  if (!hasKey) {
    const before = Object.fromEntries(ENGINE_CODES.map((code) => [code, state.points[code]!]))
    for (const code of ENGINE_CODES) {
      points[code] = { condition: 'NOT_INSPECTABLE', note: KEY_MISSING_NOTE, photos: '' }
    }
    return { ...state, hasKey, points, engineBeforeKeyOff: before }
  }
  for (const code of ENGINE_CODES) {
    points[code] = state.engineBeforeKeyOff?.[code] ?? EMPTY_POINT
  }
  return { ...state, hasKey, points, engineBeforeKeyOff: null }
}

export function formReducer(state: FormState, action: FormAction): FormState {
  switch (action.type) {
    case 'vehicle':
      return { ...state, vehicleId: action.vehicleId }
    case 'inspectorName':
      return { ...state, inspectorName: action.value }
    case 'hasKey':
      return switchKey(state, action.value)
    case 'condition':
      return isEngineLocked(state, action.code) ? state : setPoint(state, action.code, { condition: action.value })
    case 'clear':
      return isEngineLocked(state, action.code) ? state : setPoint(state, action.code, EMPTY_POINT)
    case 'markSectionGood': {
      const codes = emptyEditableCodes(state, action.section)
      if (codes.length === 0) return state
      const points = { ...state.points }
      for (const code of codes) points[code] = { ...points[code]!, condition: 'GOOD' }
      return { ...state, points }
    }
    case 'note':
      return setPoint(state, action.code, { note: action.value })
    case 'photos':
      return setPoint(state, action.code, { photos: action.value })
    case 'reset':
      return action.state
  }
}

export function parsePhotos(raw: string): string[] {
  return [...new Set(raw.split(',').map((name) => name.trim()).filter((name) => name !== ''))]
}

// Request items: points without a condition are not sent (the backend accepts a subset for drafts).
export function toItems(state: FormState): Item[] {
  const items: Item[] = []
  for (const { point_code } of POINTS) {
    const point = state.points[point_code]!
    if (point.condition === null) continue
    const note = point.note.trim()
    items.push({ point_code, condition: point.condition, note: note === '' ? null : note, photo_refs: parsePhotos(point.photos) })
  }
  return items
}

export function filledCount(state: FormState): number {
  return Object.values(state.points).filter((point) => point.condition !== null).length
}

// Compares what would be sent to the server, so edits that are never sent do not count.
export function isDirty(state: FormState, baseline: FormState): boolean {
  const sent = (s: FormState) => JSON.stringify([s.vehicleId, s.inspectorName, s.hasKey, toItems(s)])
  return sent(state) !== sent(baseline)
}
