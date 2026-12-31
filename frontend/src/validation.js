// Rules from docs/CONTRACT.md. Values arrive as trimmed strings.
const applicationRules = {
  fullName: [/./, 'Enter your full name'],
  email: [/^[^\s@]+@[^\s@]+\.[^\s@]+$/, 'Enter a valid email address, like name@example.com'],
  phone: [/^\d{10}$/, 'Enter a phone number with exactly 10 digits'],
  documentType: [/./, 'Choose a document type'],
  documentNumber: [/^[A-Za-z0-9]{6,20}$/, 'Enter 6 to 20 letters or digits, without spaces'],
  employerName: [/./, 'Enter your employer’s name'],
  annualSalary: [/^(?=.*[1-9])\d+(\.\d{1,2})?$/, 'Enter a salary above 0, using digits only'],
  existingCardCount: [/^\d+$/, 'Enter a whole number, 0 or more'],
}

/** Returns { fieldName: message } for each invalid field. */
export function validateApplication(values) {
  return Object.fromEntries(
    Object.entries(applicationRules)
      .filter(([field, [pattern]]) => !pattern.test(values[field]))
      .map(([field, [, message]]) => [field, message]),
  )
}
