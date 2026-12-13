import type { Condition, Section, Status } from './api/types'

// All screen text lives here (Indonesian, as in the test document).

export const CONDITION_LABEL: Record<Condition, string> = {
  GOOD: 'Baik',
  MINOR_DAMAGE: 'Rusak ringan',
  MAJOR_DAMAGE: 'Rusak berat',
  NOT_INSPECTABLE: 'Tidak dapat diperiksa',
}

export const STATUS_LABEL: Record<Status, string> = {
  DRAFT: 'Draf',
  SUBMITTED: 'Diajukan',
  APPROVED: 'Disetujui',
  RECHECK: 'Periksa ulang',
}

export const SECTION_LABEL: Record<Section, string> = {
  EXTERIOR: 'Eksterior',
  INTERIOR: 'Interior',
  ENGINE: 'Mesin',
}

export const MESSAGE = {
  networkError: 'Tidak dapat terhubung ke server',
  unknownServerError: 'Terjadi kesalahan pada server',
} as const

export const VALIDATION = {
  vehicleRequired: 'Pilih kendaraan',
  nameRequired: 'Nama inspektur wajib diisi',
  nameTooLong: (max: number) => `Nama inspektur maksimal ${max} karakter`,
  nameControlCharacter: 'Nama inspektur tidak boleh berisi tab atau baris baru',
  conditionRequired: 'Pilih kondisi, atau kosongkan catatan dan foto',
  noteRequired: 'Catatan wajib diisi untuk kondisi Tidak dapat diperiksa',
  photoRequired: 'Isi minimal 1 nama file foto untuk kondisi Rusak berat',
  noteTooLong: (max: number) => `Catatan maksimal ${max} karakter`,
  tooManyPhotos: (max: number) => `Maksimal ${max} foto`,
  photoNameTooLong: (max: number) => `Nama file foto maksimal ${max} karakter`,
} as const
