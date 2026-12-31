import { USE_MOCKS } from './config.js'
import * as http from './http.js'
import * as mock from './mock.js'

export const { submitApplication } = USE_MOCKS ? mock : http
