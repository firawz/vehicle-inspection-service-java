import type { Condition, Section, Status } from './api/types'

// All screen text lives here (Indonesian, as in the test document).

export const CONDITION_LABEL: Record<Condition, string> = {
  GOOD: 'Baik',
  MINOR_DAMAGE: 'Rusak ringan',
  MAJOR_DAMAGE: 'Rusak berat',
  NOT_INSPECTABLE: 'Tidak dapat diperiksa',
}

export const STATUS_LABEL: Record<Status, string> = {
  DRAFT: 'Draft',
  SUBMITTED: 'Diajukan',
  APPROVED: 'Disetujui',
  RECHECK: 'Periksa ulang',
}

// Shown above the checklist. DRAFT needs no explanation.
export const STATUS_MESSAGE: Partial<Record<Status, string>> = {
  SUBMITTED: 'Sudah diajukan. Menunggu keputusan supervisor.',
  APPROVED: 'Sudah disetujui. Inspeksi ini final dan tidak dapat diubah.',
  RECHECK: 'Supervisor meminta pengecekan ulang. Perbaiki lalu ajukan lagi.',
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
  conditionMissing: 'Pilih kondisi untuk titik ini',
  noteRequired: 'Catatan wajib diisi untuk kondisi Tidak dapat diperiksa',
  photoRequired: 'Isi minimal 1 nama file foto untuk kondisi Rusak berat',
  noteTooLong: (max: number) => `Catatan maksimal ${max} karakter`,
  tooManyPhotos: (max: number) => `Maksimal ${max} foto`,
  photoNameTooLong: (max: number) => `Nama file foto maksimal ${max} karakter`,
} as const

export const SCREEN = {
  title: 'Form inspeksi kendaraan',
  newTitle: 'Inspeksi baru',
  newInspection: 'Inspeksi baru',
  panel: 'Data inspeksi',
  vehicle: 'Kendaraan',
  vehiclePlaceholder: 'Pilih kendaraan',
  vehiclesLoading: 'Memuat kendaraan…',
  vehiclesFailed: 'Daftar kendaraan gagal dimuat',
  retry: 'Coba lagi',
  inspector: 'Nama inspektur',
  hasKey: 'Kunci kendaraan tersedia',
  keyOn: 'Ada',
  keyOff: 'Tidak ada',
  statusTerm: 'Status',
  versionTerm: 'Versi',
  progressTerm: 'Kelengkapan',
  version: (version: number) => `Versi ${version}`,
  notSaved: 'Belum disimpan',
  progress: (filled: number, total: number) => `${filled}/${total} titik terisi`,
  remaining: (count: number) => `${count} titik belum diisi`,
  save: 'Simpan Draft',
  saving: 'Menyimpan…',
  submit: 'Submit',
  submitting: 'Mengajukan…',
  condition: 'Kondisi',
  clear: 'Kosongkan',
  markSectionGood: 'Tandai semua Baik',
  addDetails: 'Tambah catatan atau foto',
  note: 'Catatan',
  noteRequiredHint: 'Wajib diisi',
  photos: 'Foto',
  photosHint: 'Nama file, pisahkan dengan koma. Contoh: depan-1.jpg, depan-2.jpg',
  photosRequiredHint: 'Wajib minimal 1 nama file foto',
  lockedReason: 'Tanpa kunci: titik mesin otomatis Tidak dapat diperiksa',
  loadingInspection: 'Memuat inspeksi…',
  loadFailed: 'Inspeksi gagal dimuat',
  actions: 'Aksi inspeksi',
  conflictTitle: 'Data sudah berubah di tempat lain',
  conflictBody: 'Perubahan kamu belum hilang. Muat versi terbaru untuk melanjutkan; isian saat ini akan diganti.',
  conflictReload: 'Muat versi terbaru',
  summaryTitle: (count: number) => `${count} isian perlu diperbaiki`,
  summaryOther: 'Kesalahan lain dari server',
  notFoundTitle: 'Inspeksi tidak ditemukan',
  notFoundBody: 'Alamat ini tidak cocok dengan inspeksi yang tersimpan.',
  notFoundLink: 'Buat inspeksi baru',
  leaveConfirm: 'Perubahan belum disimpan. Tinggalkan halaman?',
} as const

export const TOAST = {
  saved: (version: number) => `Draft tersimpan (versi ${version})`,
  submitted: 'Inspeksi diajukan',
  saveFailed: (message: string) => `Gagal menyimpan: ${message}`,
  submitFailed: (message: string) => `Submit gagal: ${message}`,
  savedButSubmitFailed: (message: string) => `Draft tersimpan, tetapi submit gagal: ${message}`,
  locked: (statusLabel: string) => `Inspeksi sudah berstatus ${statusLabel}, tidak dapat diubah`,
  reloadFailed: 'Gagal memuat versi terbaru. Coba lagi.',
} as const
