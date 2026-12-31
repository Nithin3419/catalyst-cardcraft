import { ApiError } from './ApiError.js'
import { API_BASE_URL } from './config.js'

async function request(method, path, body) {
  let response
  try {
    response = await fetch(API_BASE_URL + path, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    })
  } catch {
    throw new ApiError({
      status: 0,
      message: 'We could not reach the server. Check your connection and try again.',
    })
  }

  const data = await response.json().catch(() => null)
  if (!response.ok) {
    throw new ApiError({ ...data, status: response.status })
  }
  return data
}

export const submitApplication = (application) => request('POST', '/applications', application)
