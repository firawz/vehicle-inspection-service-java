import { MESSAGE } from '../labels'
import type { FieldError } from './types'

// Empty VITE_API_URL counts as unset, so a clean clone without .env still reaches the backend.
export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/+$/, '')

// status 0 means the server could not be reached.
export class ApiError extends Error {
  readonly status: number
  readonly errors: FieldError[]

  constructor(status: number, message: string, errors: FieldError[] = []) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.errors = errors
  }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT'
  body?: unknown
  signal?: AbortSignal
}

// Fields both envelopes may carry; each one is checked before use.
interface EnvelopeFields {
  data?: unknown
  message?: unknown
  errors?: unknown
}

// Unwraps the backend envelope {success, message, data} and throws ApiError for {success: false, message, errors}.
export async function apiFetch<T>(path: string, { method = 'GET', body, signal }: RequestOptions = {}): Promise<T> {
  const headers = new Headers({ Accept: 'application/json' })
  if (body !== undefined) headers.set('Content-Type', 'application/json')

  let response: Response
  try {
    response = await fetch(API_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
      signal,
    })
  } catch (cause) {
    if (cause instanceof DOMException && cause.name === 'AbortError') throw cause
    throw new ApiError(0, MESSAGE.networkError)
  }

  const payload: unknown = await response.json().catch(() => null)
  const envelope = typeof payload === 'object' && payload !== null ? (payload as EnvelopeFields) : null
  if (response.ok && envelope && 'data' in envelope) {
    return envelope.data as T
  }
  if (envelope && typeof envelope.message === 'string') {
    const errors = Array.isArray(envelope.errors) ? (envelope.errors as FieldError[]) : []
    throw new ApiError(response.status, envelope.message, errors)
  }
  throw new ApiError(response.status, MESSAGE.unknownServerError)
}
