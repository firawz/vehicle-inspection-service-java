import { describe, expect, it } from 'vitest'
import { ApiError } from '../api/client'
import { conflictKind, toFieldErrors } from './errors'

describe('toFieldErrors', () => {
  it('keeps every reason of a point under its field key', () => {
    const { byField, unmatched } = toFieldErrors([
      { field: 'items.ENG_BAY', reason: 'ENGINE points must be NOT_INSPECTABLE when has_key is false' },
      { field: 'items.ENG_BAY', reason: 'note is required for NOT_INSPECTABLE' },
      { field: 'inspector_name', reason: 'must not be blank' },
    ])

    expect(byField['items.ENG_BAY']).toHaveLength(2)
    expect(byField.inspector_name).toEqual(['must not be blank'])
    expect(unmatched).toEqual([])
  })

  it('maps R5 missing points onto their rows', () => {
    const { byField } = toFieldErrors([{ field: 'items.INT_TRUNK', reason: 'point is not filled' }])

    expect(byField['items.INT_TRUNK']).toEqual(['point is not filled'])
  })

  it('returns errors without a matching input as unmatched', () => {
    const odd = [
      { field: 'items[3].point_code', reason: 'point_code is required' },
      { field: 'to', reason: 'DRAFT cannot move to APPROVED' },
      { field: 'items.NOPE', reason: 'unknown point_code' },
    ]

    const { byField, unmatched } = toFieldErrors(odd)

    expect(byField).toEqual({})
    expect(unmatched).toEqual(odd)
  })
})

describe('conflictKind', () => {
  it('reads a stale version from PUT', () => {
    const error = new ApiError(409, 'Stale version', [{ field: 'version', reason: 'expected 4 but got 3' }])

    expect(conflictKind(error)).toBe('stale')
  })

  it('reads a status that cannot be edited from PUT', () => {
    const error = new ApiError(409, 'Inspection cannot be modified', [{ field: 'status', reason: 'SUBMITTED inspections cannot be modified' }])

    expect(conflictKind(error)).toBe('locked')
  })

  it('reads an illegal transition from E6 as locked', () => {
    const error = new ApiError(409, 'Illegal transition', [{ field: 'to', reason: 'SUBMITTED cannot move to SUBMITTED' }])

    expect(conflictKind(error)).toBe('locked')
  })

  it('is null for errors that are not 409', () => {
    expect(conflictKind(new ApiError(400, 'Validation failed', [{ field: 'version', reason: 'must not be null' }]))).toBeNull()
  })
})
