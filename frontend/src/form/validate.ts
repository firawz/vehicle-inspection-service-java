import { POINTS } from '../checklist'
import { VALIDATION } from '../labels'
import { parsePhotos, type FormState } from './model'

// Keys match the backend `field` values: 'vehicle_id', 'inspector_name', 'items.<POINT_CODE>'.
export type FieldErrors = Record<string, string[]>

// Same limits as the backend (CreateInspectionRequest, InspectionValidator). Lengths count like Java String.length().
const NAME_MAX = 100
const NOTE_MAX = 1000
const PHOTOS_MAX = 20
const PHOTO_NAME_MAX = 255

function hasControlCharacter(value: string): boolean {
  for (let i = 0; i < value.length; i++) {
    const code = value.charCodeAt(i)
    if (code < 32 || code === 127) return true
  }
  return false
}

export interface ValidateOptions {
  // Submit needs every point filled (client mirror of R5); a draft may leave points empty.
  forSubmit?: boolean
}

// Client mirror of R2/R3 and the input limits, so the user sees mistakes before a request is sent.
// R2 itself is enforced by the form model: ENGINE points are locked to NOT_INSPECTABLE while the key is off.
// The server stays the authority for R5.
export function validateForm(state: FormState, isNew: boolean, { forSubmit = false }: ValidateOptions = {}): FieldErrors {
  const errors: FieldErrors = {}
  const add = (field: string, message: string) => {
    ;(errors[field] ??= []).push(message)
  }

  if (isNew && state.vehicleId === null) add('vehicle_id', VALIDATION.vehicleRequired)

  // The page sends the trimmed name, so the limits apply to it.
  const name = state.inspectorName.trim()
  if (name === '') add('inspector_name', VALIDATION.nameRequired)
  else if (name.length > NAME_MAX) add('inspector_name', VALIDATION.nameTooLong(NAME_MAX))
  else if (hasControlCharacter(name)) add('inspector_name', VALIDATION.nameControlCharacter)

  for (const { point_code } of POINTS) {
    const point = state.points[point_code]!
    const field = `items.${point_code}`
    const photos = parsePhotos(point.photos)
    const note = point.note.trim()

    if (point.condition === null) {
      if (forSubmit) add(field, VALIDATION.conditionMissing)
      else if (note !== '' || photos.length > 0) add(field, VALIDATION.conditionRequired)
      continue
    }
    if (point.condition === 'NOT_INSPECTABLE' && note === '') add(field, VALIDATION.noteRequired)
    if (point.condition === 'MAJOR_DAMAGE' && photos.length === 0) add(field, VALIDATION.photoRequired)
    if (note.length > NOTE_MAX) add(field, VALIDATION.noteTooLong(NOTE_MAX))
    if (photos.length > PHOTOS_MAX) add(field, VALIDATION.tooManyPhotos(PHOTOS_MAX))
    if (photos.some((photo) => photo.length > PHOTO_NAME_MAX)) add(field, VALIDATION.photoNameTooLong(PHOTO_NAME_MAX))
  }
  return errors
}
