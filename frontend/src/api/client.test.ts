import { afterEach, describe, expect, it, vi } from 'vitest'
import { API_URL, ApiError, apiFetch } from './client'

function respond(status: number, body: unknown) {
  const text = typeof body === 'string' ? body : JSON.stringify(body)
  vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response(text, { status })))
}

async function caught(promise: Promise<unknown>): Promise<ApiError> {
  try {
    await promise
  } catch (error) {
    if (error instanceof ApiError) return error
    throw error
  }
  throw new Error('expected apiFetch to throw')
}

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('apiFetch', () => {
  it('returns the data of a success envelope', async () => {
    respond(200, { success: true, message: 'ok', data: [{ id: 1 }] })

    await expect(apiFetch('/api/v1/vehicles')).resolves.toEqual([{ id: 1 }])
  })

  it('sends a JSON body with its content type to the API address', async () => {
    respond(201, { success: true, message: 'created', data: { id: 'x' } })

    await apiFetch('/api/v1/inspections', { method: 'POST', body: { vehicle_id: 1 } })

    const [url, init] = vi.mocked(fetch).mock.calls[0]!
    expect(url).toBe(`${API_URL}/api/v1/inspections`)
    expect(init?.method).toBe('POST')
    expect(init?.body).toBe('{"vehicle_id":1}')
    expect(new Headers(init?.headers).get('Content-Type')).toBe('application/json')
  })

  it('throws the status, message and field errors of an error envelope', async () => {
    const errors = [{ field: 'items.ENG_BAY', reason: 'note is required for NOT_INSPECTABLE' }]
    respond(400, { success: false, message: 'Validation failed', errors })

    const error = await caught(apiFetch('/api/v1/inspections'))

    expect(error.status).toBe(400)
    expect(error.message).toBe('Validation failed')
    expect(error.errors).toEqual(errors)
  })

  it('keeps the 409 status so a stale version can be told apart', async () => {
    respond(409, { success: false, message: 'Stale version', errors: [{ field: 'version', reason: 'expected 3 but got 2' }] })

    const error = await caught(apiFetch('/api/v1/inspections/x', { method: 'PUT', body: {} }))

    expect(error.status).toBe(409)
    expect(error.errors[0]?.field).toBe('version')
  })

  it('turns an error envelope without errors into an empty list', async () => {
    respond(404, { success: false, message: 'Inspection not found', errors: null })

    const error = await caught(apiFetch('/api/v1/inspections/x'))

    expect(error.status).toBe(404)
    expect(error.errors).toEqual([])
  })

  it('reports a failed connection as status 0', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    const error = await caught(apiFetch('/api/v1/vehicles'))

    expect(error.status).toBe(0)
    expect(error.message).toBe('Tidak dapat terhubung ke server')
  })

  it('reports a body that is not an envelope as a server error', async () => {
    respond(502, '<html>Bad Gateway</html>')

    const error = await caught(apiFetch('/api/v1/vehicles'))

    expect(error.status).toBe(502)
    expect(error.message).toBe('Terjadi kesalahan pada server')
  })

  it('lets a cancelled request stay a cancellation', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new DOMException('aborted', 'AbortError')))

    await expect(apiFetch('/api/v1/vehicles')).rejects.toMatchObject({ name: 'AbortError' })
  })
})
