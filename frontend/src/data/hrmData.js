// Today on this computer, as an ISO day.
export function localDay() {
  const now = new Date()
  return new Date(now.getTime() - now.getTimezoneOffset() * 60_000).toISOString().slice(0, 10)
}
// Fixed while the page is open, so every figure agrees. lib/session.js reloads on a new day.
export const TODAY = localDay()

export const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']

// What the forms and filters offer.
export const departments = [
  'Cloud', 'Consulting', 'Data', 'Design', 'Development', 'Engineering', 'Finance', 'Legal', 'Marketing', 'Operations', 'People', 'Product', 'Sales', 'Security', 'Support',
]
export const leads = [
  'Amelia', 'Ananya', 'Arjun', 'Chloe', 'Christopher', 'Daniel', 'Donald', 'Eleanor', 'Grace', 'Helena', 'Henrik', 'Jonathan', 'Kenji', 'Leila', 'Meera', 'Omar', 'Priya', 'Rachel', 'Sofia', 'Victor', 'Viktor',
]
export const contractTypes = ['Permanent', 'Contract', 'Probation']
export const workingFormats = ['Office', 'Hybrid', 'Remote']

export const emailFor = (name) =>
  `${name.normalize('NFD').replace(/[^a-z ]/gi, '').trim().toLowerCase().replace(/ +/g, '.')}@example.com`

// Sample figures, until there is a survey.
export const satisfaction = [
  { label: 'Satisfied', count: 6597 },
  { label: 'Not satisfied', count: 1449 },
]
