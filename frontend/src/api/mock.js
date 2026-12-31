import { ApiError } from './ApiError.js'

/*
 * Mock backend. It forgets everything when the page reloads.
 * Special document numbers trigger errors:
 *   FIELD400 -> 400 with fieldErrors for email and documentNumber
 *   DOWN503  -> 503, as if application-service were stopped
 *   any number submitted twice -> 409
 */
const applications = new Map()
let nextId = 1

const delay = () => new Promise((resolve) => setTimeout(resolve, 400))

export async function submitApplication(application) {
  await delay()

  const { documentNumber } = application
  if (documentNumber === 'FIELD400') {
    throw new ApiError({
      status: 400,
      code: 'BAD_REQUEST',
      message: 'Request validation failed',
      fieldErrors: [
        { field: 'email', message: 'must be a well-formed email address' },
        { field: 'documentNumber', message: 'must be 6-20 letters or digits' },
      ],
    })
  }
  if (documentNumber === 'DOWN503') {
    throw new ApiError({
      status: 503,
      code: 'SERVICE_UNAVAILABLE',
      message: 'application-service is not available',
    })
  }
  if ([...applications.values()].some((saved) => saved.documentNumber === documentNumber)) {
    throw new ApiError({
      status: 409,
      code: 'CONFLICT',
      message: 'An active application already exists for this document number',
    })
  }

  const applicationId = nextId++
  applications.set(applicationId, application)
  return { applicationId, status: 'PENDING' }
}
