import { fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, expect, test, vi } from 'vitest'
import { submitApplication } from '../api/index.js'
import { ApiError } from '../api/ApiError.js'
import App from '../App.jsx'

vi.mock('../api/index.js', () => ({ submitApplication: vi.fn() }))

beforeEach(() => {
  submitApplication.mockReset()
  render(<MemoryRouter><App /></MemoryRouter>)
})

const type = (label, value) => fireEvent.change(screen.getByLabelText(label), { target: { value } })
const submit = () => fireEvent.click(screen.getByRole('button'))

function fillForm() {
  type('Full name', ' Asha Rao ')
  type('Email', 'asha@example.com')
  type('Phone number', '9876543210')
  type('Document type', 'PASSPORT')
  type('Document number', 'P1234567')
  type('Employer name', 'Acme')
  type('Annual salary', '850000')
  type('Credit cards you already have', '0')
}

test('shows errors, focuses the first one and does not call the API when empty', () => {
  submit()
  expect(screen.getByLabelText('Full name')).toHaveAccessibleDescription('Enter your full name')
  expect(screen.getByLabelText('Full name')).toHaveFocus()
  expect(submitApplication).not.toHaveBeenCalled()

  type('Full name', 'Asha')
  expect(screen.queryByText('Enter your full name')).not.toBeInTheDocument()
})

test('submits the contract body once and opens the status page', async () => {
  submitApplication.mockResolvedValue({ applicationId: 7, status: 'PENDING' })
  fillForm()
  submit()
  expect(screen.getByRole('button')).toBeDisabled()
  submit()

  expect(await screen.findByRole('heading', { name: 'Application status' })).toBeInTheDocument()
  expect(submitApplication).toHaveBeenCalledExactlyOnceWith({
    fullName: 'Asha Rao', email: 'asha@example.com', phone: '9876543210', documentType: 'PASSPORT',
    documentNumber: 'P1234567', employerName: 'Acme', annualSalary: 850000, existingCardCount: 0,
  })
})

test('shows API fieldErrors beside the matching inputs', async () => {
  submitApplication.mockRejectedValue(new ApiError({
    status: 400,
    message: 'Request validation failed',
    fieldErrors: [
      { field: 'email', message: 'must be a well-formed email address' },
      { field: 'surprise', message: 'is wrong' },
    ],
  }))
  fillForm()
  submit()

  expect(await screen.findByRole('alert')).toHaveTextContent('surprise: is wrong')
  expect(screen.getByLabelText('Email')).toHaveAccessibleDescription('must be a well-formed email address')
  expect(screen.getByLabelText('Email')).toHaveFocus()
  expect(screen.getByRole('button')).toBeEnabled()
})

test('shows the API message when no field is at fault, and keeps the answers', async () => {
  submitApplication.mockRejectedValue(new ApiError({ status: 409, message: 'Already exists', fieldErrors: [] }))
  fillForm()
  submit()
  expect(await screen.findByRole('alert')).toHaveTextContent('Already exists')
  expect(screen.getByLabelText('Phone number')).toHaveValue('9876543210')
})
