import { expect, test } from 'vitest'
import { validateApplication } from './validation.js'

const valid = {
  fullName: 'Asha Rao', email: 'asha@example.com', phone: '9876543210', documentType: 'PASSPORT',
  documentNumber: 'P1234567', employerName: 'Acme', annualSalary: '850000', existingCardCount: '0',
}

test('accepts valid values', () => {
  expect(validateApplication(valid)).toEqual({})
  expect(validateApplication({ ...valid, annualSalary: '0.50' })).toEqual({})
})

test('requires every field', () => {
  const empty = Object.fromEntries(Object.keys(valid).map((field) => [field, '']))
  expect(Object.keys(validateApplication(empty))).toEqual(Object.keys(valid))
})

test.each([
  ['email', 'asha@'],
  ['phone', '987654321'],
  ['phone', '98765432101'],
  ['documentNumber', 'P1234'],
  ['documentNumber', 'P'.repeat(21)],
  ['documentNumber', 'P123-4567'],
  ['annualSalary', '0'],
  ['annualSalary', '0.00'],
  ['annualSalary', '-5'],
  ['annualSalary', '1e5'],
  ['existingCardCount', '-1'],
  ['existingCardCount', '1.5'],
])('rejects %s "%s"', (field, value) => {
  expect(Object.keys(validateApplication({ ...valid, [field]: value }))).toEqual([field])
})
