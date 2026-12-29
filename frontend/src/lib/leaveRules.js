import { countryOf, daysBetween, longDate, plural, workingDays } from './format'

export const UNPAID = 'Unpaid leave' // has no yearly limit
const CALENDAR_KINDS = ['Maternity leave'] // weekends and holidays count too
const LONGEST = 366

const overlaps = (a, b) => a.from <= b.to && a.to >= b.from

// The holidays someone in this country gets: their own and those for everywhere.
export const holidaysIn = (holidays, country) => holidays.filter((holiday) => holiday.country === '' || holiday.country === country)

export const leaveDays = (kind, from, to, holidays) => (CALENDAR_KINDS.includes(kind) ? daysBetween(from, to) + 1 : workingDays(from, to, holidays))

function daysInYear({ kind, from, to }, year, holidays) {
  const first = from > `${year}-01-01` ? from : `${year}-01-01`
  const last = to < `${year}-12-31` ? to : `${year}-12-31`
  return first > last ? 0 : leaveDays(kind, first, last, holidays)
}

// The requests this person in HR can decide on: never their own, and HR for one country leaves
// other people in HR to HR for all countries. The backend checks the same.
export const toReview = (requests, account) =>
  requests.filter((request) => request.status === 'pending' && request.employeeId !== account.employeeId && !(account.country && request.hr))

export const teammatesAway = (request, person, requests) =>
  requests.filter((other) =>
    other.status === 'approved' && other.employeeId !== person.id && other.person.department === person.department && overlaps(request, other),
  ).map((other) => other.person.name)

// Returns { errors, days, skipped, balances, away } for a request that is being filled in.
// `years` holds what the backend says is left, as { 2026: [{ kind, left }] }.
export function checkLeave({ employee, kind, from, to }, requests, allHolidays, years) {
  const errors = {}
  if (!employee) errors.employeeId = 'Choose who the leave is for.'
  if (!from) errors.from = 'Choose the first day.'
  if (!to) errors.to = 'Choose the last day.'
  if (Object.keys(errors).length > 0) return { errors }

  if (from < employee.start) errors.from = `${employee.name} starts on ${longDate(employee.start)}.`
  else if (to < from) errors.to = 'The last day is before the first day.'
  else if (daysBetween(from, to) > LONGEST) errors.to = 'Leave can be up to a year long.'
  else if (employee.lastDay && to > employee.lastDay) errors.to = `${employee.name}’s last working day is ${longDate(employee.lastDay)}.`
  if (Object.keys(errors).length > 0) return { errors }

  const holidays = holidaysIn(allHolidays, countryOf(employee.location))
  const days = leaveDays(kind, from, to, holidays)
  const calendar = CALENDAR_KINDS.includes(kind)
  const skipped = calendar ? 0 : workingDays(from, to) - days // holidays that fall on a weekday
  if (workingDays(from, to, holidays) === 0) return { errors: { to: 'These dates are all weekends or holidays.' } }
  if (requests.some((other) => other.employeeId === employee.id && other.status !== 'declined' && overlaps({ from, to }, other))) {
    return { errors: { from: `${employee.name} already has leave on some of these dates.` } }
  }

  const balances = []
  for (const year of new Set([Number(from.slice(0, 4)), Number(to.slice(0, 4))])) {
    const left = years[year]?.find((balance) => balance.kind === kind)?.left
    if (left === undefined) continue // unpaid, or still loading: the backend checks again anyway
    const needed = daysInYear({ kind, from, to }, year, holidays)
    if (needed > left) errors.kind = `This needs ${plural(needed, 'day')} from ${year}, and ${left === 0 ? 'none are' : `${left} ${left === 1 ? 'is' : 'are'}`} left. Shorten it or choose another type.`
    else if (needed > 0) balances.push({ year, left, after: left - needed })
  }
  return { errors, days, calendar, skipped, balances, away: teammatesAway({ from, to }, employee, requests) }
}
