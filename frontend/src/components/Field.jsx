/** A labelled input (or a select, when children are given) with its error message. */
export default function Field({ label, name, hint, error, children, ...props }) {
  const Control = children ? 'select' : 'input'
  const describedBy = [hint && `${name}-hint`, error && `${name}-error`].filter(Boolean).join(' ')

  return (
    <div className="field">
      <label htmlFor={name}>{label}</label>
      {hint && <p id={`${name}-hint`} className="hint">{hint}</p>}
      <Control
        id={name}
        name={name}
        aria-required="true"
        aria-invalid={Boolean(error)}
        aria-describedby={describedBy || undefined}
        {...props}
      >
        {children}
      </Control>
      {error && <p id={`${name}-error`} className="field-error">{error}</p>}
    </div>
  )
}
