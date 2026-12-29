// Sample attendance: one record per working day, from 2022 to today.
// Every period is aggregated from these same records, so the views always agree.
// To use real data, replace `records` with rows shaped { date, onTime, late, absent }.

import { TODAY } from './hrmData'

const DAY = 86_400_000
const START = Date.UTC(2022, 0, 3)
const END = Date.parse(TODAY)
const SPAN = Date.UTC(2026, 11, 24) - START // how long the sample takes to settle

// Seeded, so the sample is identical on every load.
function createRandom(seed) {
  let state = seed
  return () => {
    state = (state * 1664525 + 1013904223) % 4294967296
    return state / 4294967296
  }
}

function buildRecords() {
  const random = createRandom(42)
  const records = []
  for (let time = START; time <= END; time += DAY) {
    const date = new Date(time)
    const weekday = date.getUTCDay()
    if (weekday === 0 || weekday === 6) continue

    const progress = Math.min(1, (time - START) / SPAN)
    const season = Math.cos((date.getUTCMonth() / 12) * 2 * Math.PI) // peaks in winter
    const staff = Math.round(5200 + progress * 2846)
    const lateRate = 0.122 - progress * 0.03 + season * 0.012 + (weekday === 1 ? 0.018 : 0) + (random() - 0.5) * 0.03
    const absentRate = 0.052 - progress * 0.008 + season * 0.011 + (weekday === 5 ? 0.012 : 0) + (random() - 0.5) * 0.018
    const late = Math.round(staff * lateRate)
    const absent = Math.round(staff * absentRate)
    records.push({ date, late, absent, onTime: staff - late - absent })
  }
  return records
}

const records = buildRecords()

const format = (options) => {
  const formatter = new Intl.DateTimeFormat('en-GB', { ...options, timeZone: 'UTC' })
  return (date) => formatter.format(date)
}
const dayMonth = format({ day: 'numeric', month: 'short' })
const fullDay = format({ weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' })
const shortMonth = format({ month: 'short' })
const month = (date) => shortMonth(date).slice(0, 3) // en-GB says "Sept"; every other chart says "Sep"
const fullMonth = format({ month: 'long', year: 'numeric' })
const quarter = (date) => Math.floor(date.getUTCMonth() / 3) + 1
const year = (date) => date.getUTCFullYear()
const monday = (date) => new Date(date.getTime() - ((date.getUTCDay() + 6) % 7) * DAY)

export const series = [
  { id: 'onTime', label: 'On time', tone: 1 },
  { id: 'late', label: 'Late arrival', tone: 2 },
  { id: 'absent', label: 'Absent', tone: 3 },
]

export const periods = [
  { id: 'daily', label: 'Daily', count: 14, range: 'last 14 working days', key: (d) => d.getTime(), tick: dayMonth, title: fullDay },
  { id: 'weekly', label: 'Weekly', count: 12, range: 'last 12 weeks', key: (d) => monday(d).getTime(), tick: (d) => dayMonth(monday(d)), title: (d) => `Week of ${dayMonth(monday(d))} ${year(monday(d))}` },
  { id: 'monthly', label: 'Monthly', count: 12, range: 'last 12 months', key: (d) => `${year(d)}-${d.getUTCMonth()}`, tick: month, title: fullMonth },
  { id: 'quarterly', label: 'Quarterly', count: 8, range: 'last 8 quarters', key: (d) => `${year(d)}-${quarter(d)}`, tick: (d) => `Q${quarter(d)} ’${String(year(d)).slice(2)}`, title: (d) => `Q${quarter(d)} ${year(d)}` },
  { id: 'yearly', label: 'Yearly', count: 5, range: 'last 5 years', key: year, tick: (d) => String(year(d)), title: (d) => String(year(d)) },
]

function toRates({ onTime, late, absent }) {
  const total = onTime + late + absent
  return { onTime: (onTime / total) * 100, late: (late / total) * 100, absent: (absent / total) * 100 }
}

function sum(rows) {
  return rows.reduce(
    (acc, row) => ({ onTime: acc.onTime + row.onTime, late: acc.late + row.late, absent: acc.absent + row.absent }),
    { onTime: 0, late: 0, absent: 0 },
  )
}

export function getAttendance(periodId) {
  const period = periods.find((item) => item.id === periodId)
  const groups = new Map()
  for (const record of records) {
    const key = period.key(record.date)
    if (!groups.has(key)) groups.set(key, [])
    groups.get(key).push(record)
  }
  const shown = [...groups.entries()].slice(-period.count)
  return {
    range: period.range,
    average: toRates(sum(shown.flatMap(([, rows]) => rows))),
    points: shown.map(([key, rows]) => ({
      key,
      tick: period.tick(rows[0].date),
      title: period.title(rows[0].date),
      ...toRates(sum(rows)),
    })),
  }
}

// Share of people absent on each weekday, for every month of one year.
export function getAbsencePattern(year) {
  return ['Mon', 'Tue', 'Wed', 'Thu', 'Fri'].map((weekday, dayIndex) => ({
    weekday,
    rates: Array.from({ length: 12 }, (_, monthIndex) =>
      toRates(sum(records.filter(({ date }) =>
        date.getUTCFullYear() === year && date.getUTCMonth() === monthIndex && date.getUTCDay() === dayIndex + 1,
      ))).absent,
    ),
  }))
}

// One person's last working days, newest first. Approved leave shows as leave;
// the rest is sample data that stays the same for each person and day.
export function getPersonAttendance(employee, requests, count = 10) {
  const leave = requests.filter((request) => request.employeeId === employee.id && request.status === 'approved')
  const days = []
  for (let time = END; days.length < count; time -= DAY) {
    const date = new Date(time)
    const iso = date.toISOString().slice(0, 10)
    if (iso < employee.start) break
    if ([0, 6].includes(date.getUTCDay())) continue
    const random = createRandom(employee.id * 7919 + time / DAY)
    random()
    random()
    const roll = random()
    const onLeave = leave.some((request) => request.from <= iso && request.to >= iso)
    days.push({ iso, title: fullDay(date), status: onLeave ? 'On leave' : roll < 0.05 ? 'Absent' : roll < 0.17 ? 'Late' : 'On time' })
  }
  return days
}
