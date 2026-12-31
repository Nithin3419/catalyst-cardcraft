import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { submitApplication } from '../api/index.js'
import Field from '../components/Field.jsx'
import { validateApplication } from '../validation.js'

const EMPTY_FORM = {
  fullName: '',
  email: '',
  phone: '',
  documentType: '',
  documentNumber: '',
  employerName: '',
  annualSalary: '',
  existingCardCount: '',
}

/** Splits an API error into messages for known inputs and one message for the whole form. */
function splitError(error) {
  const fields = {}
  const other = []
  for (const { field, message } of error.fieldErrors ?? []) {
    if (field in EMPTY_FORM) {
      fields[field] = fields[field] ? `${fields[field]}; ${message}` : message
    } else {
      other.push(`${field}: ${message}`)
    }
  }
  const hasFieldMessages = Object.keys(fields).length > 0
  const summary = hasFieldMessages ? 'Please correct the highlighted fields.' : error.message
  return { fields, form: [summary, ...other].join(' ') }
}

export default function ApplicationPage() {
  const navigate = useNavigate()
  const formRef = useRef(null)
  const [values, setValues] = useState(EMPTY_FORM)
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [failedAttempts, setFailedAttempts] = useState(0)

  // After a failed submit, move to the first input that needs fixing.
  useEffect(() => {
    if (failedAttempts > 0) formRef.current.querySelector('[aria-invalid="true"]')?.focus()
  }, [failedAttempts])

  function showErrors(fields, form = '') {
    setErrors(fields)
    setFormError(form)
    setFailedAttempts((count) => count + 1)
  }

  function handleChange({ target: { name, value } }) {
    setValues((current) => ({ ...current, [name]: value }))
    setErrors((current) => ({ ...current, [name]: undefined }))
  }

  async function handleSubmit(event) {
    event.preventDefault()
    if (submitting) return

    const trimmed = Object.fromEntries(
      Object.entries(values).map(([field, value]) => [field, value.trim()]),
    )
    const invalid = validateApplication(trimmed)
    if (Object.keys(invalid).length > 0) {
      showErrors(invalid)
      return
    }

    setErrors({})
    setFormError('')
    setSubmitting(true)
    try {
      const { applicationId } = await submitApplication({
        ...trimmed,
        annualSalary: Number(trimmed.annualSalary),
        existingCardCount: Number(trimmed.existingCardCount),
      })
      navigate(`/applications/${applicationId}`)
    } catch (error) {
      const { fields, form } = splitError(error)
      showErrors(fields, form)
      setSubmitting(false)
    }
  }

  const field = (name) => ({ name, value: values[name], error: errors[name], onChange: handleChange })

  return (
    <section>
      <h1>Apply for a credit card</h1>
      <p>All fields are required.</p>

      {formError && <p role="alert" className="form-error">{formError}</p>}

      <form ref={formRef} onSubmit={handleSubmit} noValidate>
        <fieldset>
          <legend>About you</legend>
          <Field label="Full name" autoComplete="name" maxLength={255} {...field('fullName')} />
          <Field label="Email" type="email" autoComplete="email" maxLength={255} {...field('email')} />
          <Field label="Phone number" hint="10 digits, without spaces or country code" type="tel" autoComplete="tel-national" {...field('phone')} />
        </fieldset>

        <fieldset>
          <legend>Identity document</legend>
          <Field label="Document type" {...field('documentType')}>
            <option value="">Choose one</option>
            <option value="PASSPORT">Passport</option>
            <option value="NATIONAL_ID">National ID</option>
            <option value="DRIVING_LICENSE">Driving license</option>
          </Field>
          <Field label="Document number" hint="6 to 20 letters or digits" autoComplete="off" {...field('documentNumber')} />
        </fieldset>

        <fieldset>
          <legend>Work and finances</legend>
          <Field label="Employer name" autoComplete="organization" maxLength={255} {...field('employerName')} />
          <Field label="Annual salary" hint="Digits only, for example 850000" inputMode="decimal" maxLength={15} {...field('annualSalary')} />
          <Field label="Credit cards you already have" hint="Enter 0 if you have none" inputMode="numeric" maxLength={9} {...field('existingCardCount')} />
        </fieldset>

        <button type="submit" disabled={submitting}>
          {submitting ? 'Submitting…' : 'Submit application'}
        </button>
      </form>
    </section>
  )
}
