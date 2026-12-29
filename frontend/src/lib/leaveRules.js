import { daysBetween, longDate, plural, workingDays } from './format'

export const leaveKinds = ['Annual leave', 'Sick leave', 'Parental leave', 'Unpaid leave']
const ANNUAL_DAYS = 25
const TRACKED_YEAR = 2026 // `leaveTaken` on an employee covers this year, before the requests we hold
const LONGEST = 366

const overlaps = (a, b) => a.from <= b.to && a.to >= b.from

function daysInYear({ from, to }, year, holidays) {
  const first = from > `${year}-01-01` ? from : `${year}-01-01`
  const last = to < `${year}-12-31` ? to : `${year}-12-31`
  return first > last ? 0 : workingDays(first, last, holidays)
}

// A full year is 25 days; people who start part-way through get a share of it.
function allowance(employee, year) {
  const [startYear, startMonth] = employee.start.split('-').map(Number)
  if (startYear > year) return 0
  return startYear < year ? ANNUAL_DAYS : Math.ceil((ANNUAL_DAYS * (13 - startMonth)) / 12)
}

// Pending requests count as used, so the same days can't be promised twice.
export function annualBalance(employee, year, requests, holidays) {
  const booked = requests
    .filter((request) => request.employeeId === employee.id && request.kind === 'Annual leave' && request.status !== 'declined')
    .reduce((sum, request) => sum + daysInYear(request, year, holidays), 0)
  const total = allowance(employee, year)
  const used = (year === TRACKED_YEAR ? employee.leaveTaken : 0) + booked
  return { total, used, left: Math.max(0, total - used) }
}

export const teammatesAway = (request, person, requests) =>
  requests.filter((other) =>
    other.status === 'approved' && other.employeeId !== person.id && other.person.department === person.department && overlaps(request, other),
  ).map((other) => other.person.name)

// Returns { errors, days, skipped, balances, away } for a request that is being filled in.
export function checkLeave({ employee, kind, from, to }, requests, holidays) {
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

  const days = workingDays(from, to, holidays)
  const skipped = workingDays(from, to) - days // holidays that fall on a weekday
  if (days === 0) return { errors: { to: 'These dates are all weekends or holidays.' } }
  if (requests.some((other) => other.employeeId === employee.id && other.status !== 'declined' && overlaps({ from, to }, other))) {
    return { errors: { from: `${employee.name} already has leave on some of these dates.` } }
  }

  const balances = []
  if (kind === 'Annual leave') {
    for (const year of new Set([Number(from.slice(0, 4)), Number(to.slice(0, 4))])) {
      const needed = daysInYear({ from, to }, year, holidays)
      const { left } = annualBalance(employee, year, requests, holidays)
      if (needed > left) errors.kind = `This needs ${plural(needed, 'day')} from ${year}, and ${left === 0 ? 'none are' : `${left} ${left === 1 ? 'is' : 'are'}`} left. Shorten it or choose another type.`
      else if (needed > 0) balances.push({ year, left, after: left - needed })
    }
  }
  return { errors, days, skipped, balances, away: teammatesAway({ from, to }, employee, requests) }
}
