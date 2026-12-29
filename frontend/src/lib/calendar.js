import { PAYDAY } from '../data/payroll'
import { addDays, dateRange, daysBetween, inYear, parseDay, plural } from './format'

export const eventKinds = [
  { id: 'holiday', label: 'Holidays' },
  { id: 'leave', label: 'Leave' },
  { id: 'people', label: 'Joiners and leavers' },
  { id: 'birthday', label: 'Birthdays' },
  { id: 'anniversary', label: 'Anniversaries' },
  { id: 'payday', label: 'Payday' },
]
const kindOrder = eventKinds.map((kind) => kind.id)

// Whole weeks, Monday first, that cover a month given as "2026-12".
export function monthWeeks(month) {
  const first = `${month}-01`
  const start = addDays(first, -((parseDay(first).getUTCDay() + 6) % 7))
  const weeks = []
  for (let day = start; day.slice(0, 7) <= month; day = addDays(day, 7)) {
    weeks.push(Array.from({ length: 7 }, (_, index) => addDays(day, index)))
  }
  return weeks
}

// Moves by whole months and keeps the day, or uses the last day of a shorter month.
export function addMonths(iso, count) {
  const [year, month, day] = iso.split('-').map(Number)
  const last = new Date(Date.UTC(year, month + count, 0)).getUTCDate()
  return new Date(Date.UTC(year, month - 1 + count, Math.min(day, last))).toISOString().slice(0, 10)
}

// Everything between two days: { id, kind, label, title, detail, from, to, pending }, plus
// the employeeId or holidayId it belongs to.
export function getEvents({ employees, requests, holidays }, from, to) {
  const firstYear = Number(from.slice(0, 4))
  const lastYear = Number(to.slice(0, 4))
  const years = Array.from({ length: lastYear - firstYear + 1 }, (_, index) => firstYear + index)
  const events = requests
    .filter((request) => request.status !== 'declined')
    .map((request) => ({
      id: `leave-${request.id}`, kind: 'leave', employeeId: request.employeeId, from: request.from, to: request.to,
      label: request.person.name, title: request.person.name, detail: `${request.kind}, ${dateRange(request.from, request.to)}`,
      pending: request.status === 'pending',
    }))

  for (const { id, name, date, yearly, country } of holidays) {
    for (const day of yearly ? years.map((year) => inYear(date, year)) : [date]) {
      events.push({ id: `holiday-${id}-${day}`, kind: 'holiday', holidayId: id, from: day, to: day, label: name, title: name, detail: `Public holiday${country ? `, ${country}` : ''}` })
    }
  }

  const single = (employee, kind, type, day, label, detail) =>
    events.push({ id: `${type}-${employee.id}-${day}`, kind, employeeId: employee.id, from: day, to: day, label, title: employee.name, detail })

  for (const employee of employees) {
    const firstName = employee.name.split(' ')[0]
    single(employee, 'people', 'start', employee.start, `${firstName} joins`, `First day as ${employee.title}`)
    if (employee.lastDay) single(employee, 'people', 'end', employee.lastDay, `${firstName} leaves`, 'Last working day')
    const startYear = Number(employee.start.slice(0, 4))
    const worksOn = (day) => day >= employee.start && (!employee.lastDay || day <= employee.lastDay)
    for (const year of years) {
      const birthday = employee.birthday && inYear(employee.birthday, year)
      if (birthday && worksOn(birthday)) single(employee, 'birthday', 'birthday', birthday, `${firstName}’s birthday`, 'Birthday')
      const day = inYear(employee.start, year)
      const served = plural(year - startYear, 'year')
      if (year > startYear && worksOn(day)) single(employee, 'anniversary', 'years', day, `${firstName}, ${served}`, `${served} at the company`)
    }
  }
  events.push({ id: 'payday', kind: 'payday', from: PAYDAY, to: PAYDAY, label: 'Payday', title: 'Payday', detail: 'December payroll' })

  return events
    .filter((event) => event.from <= to && event.to >= from)
    .sort((a, b) => kindOrder.indexOf(a.kind) - kindOrder.indexOf(b.kind) || a.from.localeCompare(b.from) || a.title.localeCompare(b.title))
}

// Places a week's events in rows so none overlap. One-off events go first, so a
// payday is never crowded out by leave. Events that don't fit in `limit` rows are
// counted per day instead, for the "+2" at the foot of the day.
export function layoutWeek(week, events, limit) {
  const [start, end] = [week[0], week[6]]
  const taken = Array.from({ length: limit }, () => Array(7).fill(false))
  const bars = []
  const hidden = Array(7).fill(0)
  const isLeave = (bar) => Number(bar.event.kind === 'leave')
  const inWeek = events
    .filter((event) => event.from <= end && event.to >= start)
    .map((event) => ({
      event,
      first: Math.max(0, daysBetween(start, event.from)),
      last: Math.min(6, daysBetween(start, event.to)),
      startsHere: event.from >= start,
      endsHere: event.to <= end,
    }))
    .sort((a, b) => isLeave(a) - isLeave(b) || a.first - b.first || (b.last - b.first) - (a.last - a.first))
  for (const bar of inWeek) {
    const row = taken.findIndex((days) => !days.slice(bar.first, bar.last + 1).includes(true))
    if (row !== -1) {
      taken[row].fill(true, bar.first, bar.last + 1)
      bars.push({ ...bar, row })
    } else {
      for (let day = bar.first; day <= bar.last; day += 1) hidden[day] += 1
    }
  }
  return { bars, hidden }
}
