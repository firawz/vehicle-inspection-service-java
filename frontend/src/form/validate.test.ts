import { describe, expect, it } from 'vitest'
import { emptyForm, formReducer, type FormState, type PointDraft } from './model'
import { validateForm } from './validate'

function form(patch: Partial<FormState> = {}, points: Record<string, Partial<PointDraft>> = {}): FormState {
  const base = { ...emptyForm(), vehicleId: 1, inspectorName: 'Rina', ...patch }
  const merged = { ...base.points }
  for (const [code, point] of Object.entries(points)) {
    merged[code] = { ...merged[code]!, ...point }
  }
  return { ...base, points: merged }
}

describe('validateForm: header', () => {
  it('accepts a filled header with no points', () => {
    expect(validateForm(form(), true)).toEqual({})
  })

  it('needs a vehicle only for a new inspection', () => {
    expect(validateForm(form({ vehicleId: null }), true).vehicle_id).toHaveLength(1)
    expect(validateForm(form({ vehicleId: null }), false).vehicle_id).toBeUndefined()
  })

  it('needs an inspector name that is not only spaces', () => {
    expect(validateForm(form({ inspectorName: '   ' }), true).inspector_name).toHaveLength(1)
  })

  it('allows 100 characters and rejects 101, like the backend, counting the trimmed name that is sent', () => {
    expect(validateForm(form({ inspectorName: 'a'.repeat(100) }), true).inspector_name).toBeUndefined()
    expect(validateForm(form({ inspectorName: ` ${'a'.repeat(100)} ` }), true).inspector_name).toBeUndefined()
    expect(validateForm(form({ inspectorName: 'a'.repeat(101) }), true).inspector_name).toHaveLength(1)
  })

  it('rejects a tab in the name, like the backend control-character rule', () => {
    expect(validateForm(form({ inspectorName: 'Ri\tna' }), true).inspector_name).toHaveLength(1)
  })
})

describe('validateForm: R3', () => {
  it('needs a note for NOT_INSPECTABLE', () => {
    const errors = validateForm(form({}, { EXT_ROOF: { condition: 'NOT_INSPECTABLE', note: '  ' } }), true)

    expect(errors['items.EXT_ROOF']).toHaveLength(1)
  })

  it('needs at least one photo for MAJOR_DAMAGE; separators alone do not count', () => {
    expect(validateForm(form({}, { EXT_ROOF: { condition: 'MAJOR_DAMAGE', photos: ' , ,' } }), true)['items.EXT_ROOF']).toHaveLength(1)
    expect(validateForm(form({}, { EXT_ROOF: { condition: 'MAJOR_DAMAGE', photos: 'a.jpg' } }), true)).toEqual({})
  })

  it('passes the ENGINE points locked by key off, because they carry the default note', () => {
    const state = formReducer(form(), { type: 'hasKey', value: false })

    expect(validateForm(state, true)).toEqual({})
  })
})

describe('validateForm: partly filled point', () => {
  it('asks for a condition when a note or photo was typed without one', () => {
    expect(validateForm(form({}, { INT_TRUNK: { note: 'Kotor' } }), true)['items.INT_TRUNK']).toHaveLength(1)
    expect(validateForm(form({}, { INT_TRUNK: { photos: 'a.jpg' } }), true)['items.INT_TRUNK']).toHaveLength(1)
  })

  it('ignores a point that is completely empty', () => {
    expect(validateForm(form({}, { INT_TRUNK: { note: ' ', photos: ' ' } }), true)).toEqual({})
  })
})

describe('validateForm: submit completeness', () => {
  it('asks for a condition on every empty point when submitting', () => {
    const errors = validateForm(form({}, { EXT_FRONT: { condition: 'GOOD' } }), false, { forSubmit: true })

    expect(Object.keys(errors)).toHaveLength(13)
    expect(errors['items.EXT_FRONT']).toBeUndefined()
    expect(errors['items.INT_TRUNK']).toEqual(['Pilih kondisi untuk titik ini'])
  })

  it('gives one message per empty point, also when a note was typed without a condition', () => {
    const errors = validateForm(form({}, { INT_TRUNK: { note: 'Kotor' } }), false, { forSubmit: true })

    expect(errors['items.INT_TRUNK']).toEqual(['Pilih kondisi untuk titik ini'])
  })

  it('accepts a complete form, counting the ENGINE points locked by key off as filled', () => {
    let state = formReducer(form(), { type: 'hasKey', value: false })
    state = formReducer(state, { type: 'markSectionGood', section: 'EXTERIOR' })
    state = formReducer(state, { type: 'markSectionGood', section: 'INTERIOR' })

    expect(validateForm(state, false, { forSubmit: true })).toEqual({})
  })
})

describe('validateForm: backend input limits', () => {
  it('rejects a note longer than 1000 characters', () => {
    const errors = validateForm(form({}, { EXT_FRONT: { condition: 'GOOD', note: 'x'.repeat(1001) } }), true)

    expect(errors['items.EXT_FRONT']).toHaveLength(1)
  })

  it('rejects more than 20 photos', () => {
    const photos = Array.from({ length: 21 }, (_, i) => `f${i}.jpg`).join(',')

    expect(validateForm(form({}, { EXT_FRONT: { condition: 'GOOD', photos } }), true)['items.EXT_FRONT']).toHaveLength(1)
  })

  it('rejects a photo name longer than 255 characters', () => {
    const errors = validateForm(form({}, { EXT_FRONT: { condition: 'GOOD', photos: 'x'.repeat(256) } }), true)

    expect(errors['items.EXT_FRONT']).toHaveLength(1)
  })
})
