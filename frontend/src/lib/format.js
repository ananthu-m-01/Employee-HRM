const DAY = 86_400_000

export const number = (value) => Math.round(value).toLocaleString('en-US')
export const percent = (value, digits = 0) => `${value.toFixed(digits)}%`
export const money = (value) => `$${number(value)}`
export const millions = (value, digits = 1) => `$${(value / 1e6).toFixed(digits)}M`
export const change = (value, previous) => Math.round((value / previous - 1) * 100)

// Dates are ISO days ("2026-12-24") read as UTC, so they never shift by time zone.
export const parseDay = (iso) => new Date(`${iso}T00:00:00Z`)
export const daysBetween = (from, to) => Math.round((parseDay(to) - parseDay(from)) / DAY)
export const addDays = (iso, days) => new Date(parseDay(iso).getTime() + days * DAY).toISOString().slice(0, 10)
export const isWeekend = (iso) => [0, 6].includes(parseDay(iso).getUTCDay())

const formatter = (options) => {
  const format = new Intl.DateTimeFormat('en-GB', { ...options, timeZone: 'UTC' })
  return (iso) => format.format(parseDay(iso)).replace('Sept ', 'Sep ').replace(/Sept$/, 'Sep')
}
export const shortDate = formatter({ day: 'numeric', month: 'short' })
export const longDate = formatter({ day: 'numeric', month: 'long', year: 'numeric' })
export const dayAndMonth = formatter({ day: 'numeric', month: 'long' })
export const monthName = formatter({ month: 'long', year: 'numeric' })
export const weekdayName = formatter({ weekday: 'short' })
export const weekdayLetter = formatter({ weekday: 'narrow' })

export function dateRange(from, to) {
  if (from === to) return shortDate(from)
  const sameMonth = from.slice(0, 7) === to.slice(0, 7)
  return `${sameMonth ? parseDay(from).getUTCDate() : shortDate(from)}–${shortDate(to)}`
}

// The same day in another year. 29 February becomes the 28th in a common year.
export function inYear(iso, year) {
  const leapDay = iso.endsWith('-02-29') && new Date(Date.UTC(year, 2, 0)).getUTCDate() === 28
  return leapDay ? `${year}-02-28` : `${year}-${iso.slice(5)}`
}

// Moves by whole months and keeps the day, or uses the last day of a shorter month.
export function addMonths(iso, count) {
  const [year, month, day] = iso.split('-').map(Number)
  const last = new Date(Date.UTC(year, month + count, 0)).getUTCDate()
  return new Date(Date.UTC(year, month - 1 + count, Math.min(day, last))).toISOString().slice(0, 10)
}

// The country is the last part of a location: "Pune, India".
export const countryOf = (location) => location.slice(location.lastIndexOf(',') + 1).trim()

// Weekdays between two days, leaving out every holiday given.
export function workingDays(from, to, holidays = []) {
  const isHoliday = (day) => holidays.some((holiday) => (holiday.yearly ? inYear(holiday.date, day.slice(0, 4)) : holiday.date) === day)
  let total = 0
  for (let day = from; day <= to; day = addDays(day, 1)) if (!isWeekend(day) && !isHoliday(day)) total += 1
  return total
}

export const plural = (count, noun) => `${number(count)} ${noun}${count === 1 ? '' : 's'}`

// 20405 seconds as "05:40:05", and as "5h 40m". Less than an hour is only minutes.
export const clock = (seconds) => [seconds / 3600, (seconds / 60) % 60, seconds % 60].map((part) => String(Math.floor(part)).padStart(2, '0')).join(':')
export const duration = (seconds) => `${seconds >= 3600 ? `${Math.floor(seconds / 3600)}h ` : ''}${Math.floor((seconds / 60) % 60)}m`
