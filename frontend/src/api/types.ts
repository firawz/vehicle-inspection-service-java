// Shapes of the backend JSON (snake_case), taken from backend/src/main/java/com/firaz/inspection/dto/.

export type Condition = 'GOOD' | 'MINOR_DAMAGE' | 'MAJOR_DAMAGE' | 'NOT_INSPECTABLE'
export type Status = 'DRAFT' | 'SUBMITTED' | 'APPROVED' | 'RECHECK'
export type Section = 'EXTERIOR' | 'INTERIOR' | 'ENGINE'

export interface Vehicle {
  id: number
  plate_number: string
  type: string
  brand: string
  model: string
  year: number
}

export interface Item {
  point_code: string
  condition: Condition
  note: string | null
  photo_refs: string[]
}

export interface Inspection {
  id: string
  vehicle_id: number
  client_id: string | null
  inspector_name: string
  has_key: boolean
  status: Status
  version: number
  created_at: string
  updated_at: string
  items: Item[]
}

export interface FieldError {
  field: string
  reason: string
}

// E2
export interface CreateBody {
  vehicle_id: number
  inspector_name: string
  has_key: boolean
  items: Item[]
}

// E3: vehicle_id cannot change after creation.
export interface UpdateBody {
  version: number
  inspector_name: string
  has_key: boolean
  items: Item[]
}

// E6
export interface TransitionBody {
  to: Status
  actor: string
  note?: string
}
