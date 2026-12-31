import { afterEach, expect, test, vi } from 'vitest'
import * as http from './http.js'
import * as mock from './mock.js'

afterEach(() => vi.unstubAllGlobals())

const stubFetch = (status, body) => {
  const fetch = vi.fn(async () => new Response(body, { status }))
  vi.stubGlobal('fetch', fetch)
  return fetch
}

test('posts the application to the gateway', async () => {
  const fetch = stubFetch(201, '{"applicationId":7,"status":"PENDING"}')
  await expect(http.submitApplication({ phone: '1' })).resolves.toEqual({ applicationId: 7, status: 'PENDING' })
  expect(fetch).toHaveBeenCalledWith('http://localhost:8080/applications', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: '{"phone":"1"}',
  })
})

test('keeps the contract error details', async () => {
  const fieldErrors = [{ field: 'phone', message: 'must be exactly 10 digits' }]
  stubFetch(400, JSON.stringify({ status: 400, code: 'BAD_REQUEST', message: 'Invalid', fieldErrors }))
  await expect(http.submitApplication({})).rejects.toMatchObject({ status: 400, message: 'Invalid', fieldErrors })
})

test('copes with a non-JSON error and with no connection', async () => {
  stubFetch(502, '<html>')
  await expect(http.submitApplication({})).rejects.toMatchObject({ status: 502, fieldErrors: [] })
  vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
  await expect(http.submitApplication({})).rejects.toMatchObject({ status: 0, fieldErrors: [] })
})

test('the mock rejects a repeated document number with 409', async () => {
  const application = { documentNumber: 'P1234567' }
  await expect(mock.submitApplication(application)).resolves.toMatchObject({ status: 'PENDING' })
  await expect(mock.submitApplication(application)).rejects.toMatchObject({ status: 409 })
})
