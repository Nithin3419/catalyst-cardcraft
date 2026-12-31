/** A failed API call, in the contract's error format. status is 0 if there was no response. */
export class ApiError extends Error {
  constructor({ status, code, message, fieldErrors }) {
    super(message || 'Something went wrong. Please try again.')
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.fieldErrors = Array.isArray(fieldErrors) ? fieldErrors : []
  }
}
