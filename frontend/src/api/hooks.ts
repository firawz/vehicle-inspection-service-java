import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiFetch, type ApiError } from './client'
import type { CreateBody, Inspection, TransitionBody, UpdateBody, Vehicle } from './types'

const UUID_PATTERN = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

// Inspection ids are UUIDs; anything else in the URL cannot exist, so it is not fetched.
export function isUuid(value: string): boolean {
  return UUID_PATTERN.test(value)
}

export const inspectionKey = (id: string) => ['inspection', id] as const

// E1
export function useVehicles() {
  return useQuery<Vehicle[], ApiError>({
    queryKey: ['vehicles'],
    queryFn: ({ signal }) => apiFetch<Vehicle[]>('/api/v1/vehicles', { signal }),
    // The 20 vehicles come from a migration and never change while the app runs.
    staleTime: Infinity,
  })
}

// E4
export function useInspection(id: string | undefined) {
  return useQuery<Inspection, ApiError>({
    queryKey: inspectionKey(id ?? ''),
    queryFn: ({ signal }) => apiFetch<Inspection>(`/api/v1/inspections/${id}`, { signal }),
    enabled: id !== undefined && isUuid(id),
  })
}

export type SaveInput = { id?: undefined; body: CreateBody } | { id: string; body: UpdateBody }

// E2 without an id, E3 with one. The response becomes the cached inspection, so status and version update at once.
export function useSaveInspection() {
  const queryClient = useQueryClient()
  return useMutation<Inspection, ApiError, SaveInput>({
    mutationFn: (input) =>
      input.id === undefined
        ? apiFetch<Inspection>('/api/v1/inspections', { method: 'POST', body: input.body })
        : apiFetch<Inspection>(`/api/v1/inspections/${input.id}`, { method: 'PUT', body: input.body }),
    onSuccess: (inspection) => queryClient.setQueryData(inspectionKey(inspection.id), inspection),
  })
}

// E6 to SUBMITTED.
export function useSubmitInspection() {
  const queryClient = useQueryClient()
  return useMutation<Inspection, ApiError, { id: string; actor: string }>({
    mutationFn: ({ id, actor }) => {
      const body: TransitionBody = { to: 'SUBMITTED', actor }
      return apiFetch<Inspection>(`/api/v1/inspections/${id}/transition`, { method: 'POST', body })
    },
    onSuccess: (inspection) => queryClient.setQueryData(inspectionKey(inspection.id), inspection),
  })
}
