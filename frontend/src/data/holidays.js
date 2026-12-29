import { seedEmployees } from './hrmData'

// Public holidays the company observes. `yearly` ones fall on the same date every
// year; the rest (Easter, Eid, Diwali) move, so they are added one year at a time.
// `country` is empty when a holiday applies to everyone.
export const seedHolidays = [
  { id: 1, name: 'New Year’s Day', date: '2026-01-01', yearly: true, country: '' },
  { id: 2, name: 'Labour Day', date: '2026-05-01', yearly: true, country: '' },
  { id: 3, name: 'Christmas Day', date: '2026-12-25', yearly: true, country: '' },
]

export const countries = [...new Set(seedEmployees.map((employee) => employee.location.split(', ').at(-1)))].sort()
