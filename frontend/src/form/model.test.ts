import { describe, expect, it } from 'vitest'
import type { Inspection } from '../api/types'
import { emptyForm, filledCount, formReducer, fromInspection, isDirty, KEY_MISSING_NOTE, parsePhotos, toItems, type FormState } from './model'

function withPoint(state: FormState, code: string, patch: Partial<FormState['points'][string]>): FormState {
  return { ...state, points: { ...state.points, [code]: { ...state.points[code]!, ...patch } } }
}

const inspection: Inspection = {
  id: '6f1c0d52-8c1e-4a52-9d55-0a7f2d9b1c11',
  vehicle_id: 12,
  client_id: null,
  inspector_name: 'Rina',
  has_key: true,
  status: 'DRAFT',
  version: 3,
  created_at: '2026-12-14T01:00:00Z',
  updated_at: '2026-12-14T01:00:00Z',
  items: [
    { point_code: 'EXT_ROOF', condition: 'MAJOR_DAMAGE', note: 'Penyok', photo_refs: ['atap-1.jpg', 'atap-2.jpg'] },
    { point_code: 'EXT_FRONT', condition: 'GOOD', note: null, photo_refs: [] },
  ],
}

describe('emptyForm', () => {
  it('has all 14 points empty and the key present', () => {
    const state = emptyForm()

    expect(Object.keys(state.points)).toHaveLength(14)
    expect(filledCount(state)).toBe(0)
    expect(state.hasKey).toBe(true)
  })
})

describe('R2: key off locks the ENGINE points', () => {
  it('sets both ENGINE points to NOT_INSPECTABLE with the default note', () => {
    const state = formReducer(emptyForm(), { type: 'hasKey', value: false })

    for (const code of ['ENG_STARTUP', 'ENG_BAY']) {
      expect(state.points[code]).toEqual({ condition: 'NOT_INSPECTABLE', note: KEY_MISSING_NOTE, photos: '' })
    }
    expect(state.points.EXT_FRONT?.condition).toBeNull()
  })

  it('restores the earlier ENGINE values when the key comes back', () => {
    let state = withPoint(emptyForm(), 'ENG_BAY', { condition: 'MAJOR_DAMAGE', note: 'Bocor oli', photos: 'oli.jpg' })
    const before = state.points.ENG_BAY

    state = formReducer(state, { type: 'hasKey', value: false })
    state = formReducer(state, { type: 'hasKey', value: true })

    expect(state.points.ENG_BAY).toEqual(before)
    expect(state.points.ENG_STARTUP).toEqual({ condition: null, note: '', photos: '' })
  })

  it('empties the ENGINE points when the key comes back without earlier values', () => {
    let state = fromInspection({
      ...inspection,
      has_key: false,
      items: [{ point_code: 'ENG_BAY', condition: 'NOT_INSPECTABLE', note: 'Tidak ada kunci', photo_refs: [] }],
    })

    state = formReducer(state, { type: 'hasKey', value: true })

    expect(state.points.ENG_BAY).toEqual({ condition: null, note: '', photos: '' })
  })

  it('ignores condition changes and clearing on a locked ENGINE point', () => {
    const locked = formReducer(emptyForm(), { type: 'hasKey', value: false })

    expect(formReducer(locked, { type: 'condition', code: 'ENG_BAY', value: 'GOOD' })).toBe(locked)
    expect(formReducer(locked, { type: 'clear', code: 'ENG_BAY' })).toBe(locked)
  })

  it('still lets the note of a locked ENGINE point be edited', () => {
    const locked = formReducer(emptyForm(), { type: 'hasKey', value: false })

    const state = formReducer(locked, { type: 'note', code: 'ENG_BAY', value: 'Kunci dibawa pemilik' })

    expect(state.points.ENG_BAY?.note).toBe('Kunci dibawa pemilik')
  })
})

describe('point actions', () => {
  it('clear empties condition, note and photos of one point', () => {
    const filled = withPoint(emptyForm(), 'EXT_ROOF', { condition: 'MAJOR_DAMAGE', note: 'Penyok', photos: 'a.jpg' })

    const state = formReducer(filled, { type: 'clear', code: 'EXT_ROOF' })

    expect(state.points.EXT_ROOF).toEqual({ condition: null, note: '', photos: '' })
  })
})

describe('markSectionGood', () => {
  it('fills only the empty points of that section and keeps existing conditions and texts', () => {
    let state = withPoint(emptyForm(), 'EXT_ROOF', { condition: 'MAJOR_DAMAGE', note: 'Penyok', photos: 'atap.jpg' })
    state = withPoint(state, 'EXT_FRONT', { note: 'Kotor' })

    const next = formReducer(state, { type: 'markSectionGood', section: 'EXTERIOR' })

    expect(next.points.EXT_ROOF).toEqual({ condition: 'MAJOR_DAMAGE', note: 'Penyok', photos: 'atap.jpg' })
    expect(next.points.EXT_FRONT).toEqual({ condition: 'GOOD', note: 'Kotor', photos: '' })
    for (const code of ['EXT_FRONT_RIGHT', 'EXT_REAR_RIGHT', 'EXT_REAR', 'EXT_REAR_LEFT', 'EXT_FRONT_LEFT']) {
      expect(next.points[code]?.condition).toBe('GOOD')
    }
  })

  it('leaves the other sections untouched', () => {
    const next = formReducer(emptyForm(), { type: 'markSectionGood', section: 'INTERIOR' })

    expect(filledCount(next)).toBe(5)
    expect(next.points.EXT_FRONT?.condition).toBeNull()
    expect(next.points.ENG_BAY?.condition).toBeNull()
  })

  it('fills the ENGINE points while the key is available', () => {
    const next = formReducer(emptyForm(), { type: 'markSectionGood', section: 'ENGINE' })

    expect(next.points.ENG_STARTUP?.condition).toBe('GOOD')
    expect(next.points.ENG_BAY?.condition).toBe('GOOD')
  })

  it('skips the ENGINE points locked by key off', () => {
    const locked = formReducer(emptyForm(), { type: 'hasKey', value: false })

    expect(formReducer(locked, { type: 'markSectionGood', section: 'ENGINE' })).toBe(locked)
    expect(locked.points.ENG_BAY?.condition).toBe('NOT_INSPECTABLE')
  })
})

describe('fromInspection', () => {
  it('maps items onto their points and leaves the rest empty', () => {
    const state = fromInspection(inspection)

    expect(state.vehicleId).toBe(12)
    expect(state.inspectorName).toBe('Rina')
    expect(state.points.EXT_ROOF).toEqual({ condition: 'MAJOR_DAMAGE', note: 'Penyok', photos: 'atap-1.jpg, atap-2.jpg' })
    expect(state.points.EXT_FRONT).toEqual({ condition: 'GOOD', note: '', photos: '' })
    expect(filledCount(state)).toBe(2)
  })
})

describe('parsePhotos', () => {
  it('splits on commas, trims, drops empty entries and duplicates, keeps order', () => {
    expect(parsePhotos(' a.jpg, b.jpg ,a.jpg,, ')).toEqual(['a.jpg', 'b.jpg'])
  })
})

describe('toItems', () => {
  it('sends only points with a condition, in checklist order, blank note as null', () => {
    let state = withPoint(emptyForm(), 'ENG_BAY', { condition: 'GOOD', note: '   ' })
    state = withPoint(state, 'EXT_FRONT', { condition: 'MINOR_DAMAGE', note: 'Lecet', photos: 'depan.jpg' })
    state = withPoint(state, 'INT_TRUNK', { condition: null, note: 'belum dicek' })

    expect(toItems(state)).toEqual([
      { point_code: 'EXT_FRONT', condition: 'MINOR_DAMAGE', note: 'Lecet', photo_refs: ['depan.jpg'] },
      { point_code: 'ENG_BAY', condition: 'GOOD', note: null, photo_refs: [] },
    ])
  })

  it('round-trips an inspection loaded from the server', () => {
    expect(toItems(fromInspection(inspection))).toEqual([
      { point_code: 'EXT_FRONT', condition: 'GOOD', note: null, photo_refs: [] },
      { point_code: 'EXT_ROOF', condition: 'MAJOR_DAMAGE', note: 'Penyok', photo_refs: ['atap-1.jpg', 'atap-2.jpg'] },
    ])
  })
})

describe('isDirty', () => {
  it('is false for the same content and true after an edit', () => {
    const baseline = fromInspection(inspection)

    expect(isDirty(fromInspection(inspection), baseline)).toBe(false)
    expect(isDirty(formReducer(baseline, { type: 'inspectorName', value: 'Budi' }), baseline)).toBe(true)
    expect(isDirty(formReducer(baseline, { type: 'condition', code: 'INT_TRUNK', value: 'GOOD' }), baseline)).toBe(true)
  })

  it('ignores a note typed on a point without condition, because it is not sent', () => {
    const baseline = emptyForm()

    expect(isDirty(formReducer(baseline, { type: 'note', code: 'INT_TRUNK', value: 'x' }), baseline)).toBe(false)
  })
})
