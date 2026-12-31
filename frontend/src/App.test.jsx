import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { expect, test } from 'vitest'
import App from './App.jsx'

test.each([
  ['/', 'Apply for a credit card'],
  ['/applications/42', 'Application status'],
  ['/first-login', 'First login'],
  ['/change-pin', 'Change your PIN'],
  ['/nope', 'Page not found'],
])('%s shows "%s"', (path, heading) => {
  render(
    <MemoryRouter initialEntries={[path]}>
      <App />
    </MemoryRouter>,
  )
  expect(screen.getByRole('heading', { level: 1, name: heading })).toBeInTheDocument()
})
