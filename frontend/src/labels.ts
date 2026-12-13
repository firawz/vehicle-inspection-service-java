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
