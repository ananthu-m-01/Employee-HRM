import { paydayIn } from '../data/payroll'
import { addDays, addMonths, dateRange, daysBetween, inYear, monthName, number, parseDay, plural } from './format'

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

// What the backend counts for each day, and how it reads for one person and for several.
const moments = {
  start: { kind: 'people', one: (name) => `${name} joins`, many: 'joining' },
  end: { kind: 'people', one: (name) => `${name} leaves`, many: 'leaving' },
  birthday: { kind: 'birthday', one: (name) => `${name}’s birthday`, many: 'birthdays' },
  years: { kind: 'anniversary', one: (name) => `${name}, anniversary`, many: 'anniversaries' },
}
export const momentsOf = (kinds) => Object.keys(moments).filter((type) => kinds.includes(moments[type].kind))
export const momentKind = (type) => moments[type].kind
export function momentDetail({ type, title, start }, day) {
  if (type === 'start') return `First day as ${title}`
  if (type === 'end') return 'Last working day'
  return type === 'birthday' ? 'Birthday' : `${plural(Number(day.slice(0, 4)) - Number(start.slice(0, 4)), 'year')} at the company`
}

// Everything between two days: { id, kind, label, title, detail, from, to, pending }, plus the
// employeeId or holidayId it belongs to, or a `count` of people. `people` is from the backend.
export function getEvents({ people, requests, holidays }, from, to) {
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

  // One entry a day for each of these, however many people it covers.
  for (const { day, type, count, name } of people) {
    const { kind, one, many } = moments[type]
    events.push({ id: `${type}-${day}`, kind, count, from: day, to: day, title: type, label: count === 1 ? one(name.split(' ')[0]) : `${number(count)} ${many}` })
  }

  for (let month = `${from.slice(0, 7)}-01`; month <= to; month = addMonths(month, 1)) {
    const day = paydayIn(month.slice(0, 7))
    events.push({ id: `payday-${day}`, kind: 'payday', from: day, to: day, label: 'Payday', title: 'Payday', detail: `${monthName(day)} payroll` })
  }

  return events
    .filter((event) => event.from <= to && event.to >= from)
    .sort((a, b) => kindOrder.indexOf(a.kind) - kindOrder.indexOf(b.kind) || a.from.localeCompare(b.from) || a.title.localeCompare(b.title))
}

// Holidays between two days, with the same one in several countries as a single entry:
// { id, day, name, countries, items }. A holiday for everywhere has no countries.
export function groupHolidays(holidays, from, to) {
  const groups = new Map()
  for (const holiday of holidays) {
    const days = holiday.yearly ? [...new Set([from, to].map((day) => inYear(holiday.date, day.slice(0, 4))))] : [holiday.date]
    for (const day of days.filter((iso) => iso >= from && iso <= to)) {
      const id = `${day}-${holiday.name}-${holiday.country === '' ? 'all' : 'some'}`
      const group = groups.get(id) ?? { id, day, name: holiday.name, countries: [], items: [] }
      if (holiday.country) group.countries.push(holiday.country)
      group.items.push(holiday)
      groups.set(id, group)
    }
  }
  return [...groups.values()].sort((a, b) => a.day.localeCompare(b.day) || a.name.localeCompare(b.name))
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
      for (let day = bar.first; day <= bar.last; day += 1) hidden[day] += bar.event.count ?? 1
    }
  }
  return { bars, hidden }
}
