import checklist from '../../backend/src/main/resources/checklist.json'
import type { Section } from './api/types'

export interface Point {
  point_code: string
  section: Section
  label: string
}

// The JSON types its strings as plain `string`; the file is fixed test data with these exact values.
export const SECTIONS = checklist.sections as Section[]
export const POINTS = checklist.vehicle_types.CAR as Point[]

export const POINTS_BY_SECTION = Object.fromEntries(
  SECTIONS.map((section) => [section, POINTS.filter((point) => point.section === section)]),
) as Record<Section, Point[]>

export const ENGINE_CODES = POINTS_BY_SECTION.ENGINE.map((point) => point.point_code)
