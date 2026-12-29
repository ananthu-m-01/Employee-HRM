import { addDays, addMonths } from '../lib/format'
import { months, TODAY } from './hrmData'

// Sample payroll. Monthly cost per person in US dollars, January to December 2026.
const headcountByMonth = [7232, 7276, 7337, 7392, 7444, 7512, 7573, 7633, 7697, 7757, 7803, 8046]
const basePay = [4380, 4385, 4400, 4410, 4415, 4430, 4440, 4445, 4460, 4470, 4475, 4480]
const variablePay = [210, 195, 240, 215, 220, 255, 230, 225, 260, 235, 240, 410]
const benefits = [505, 505, 507, 508, 508, 510, 512, 512, 514, 515, 515, 517]

// The last day of the month.
export const paydayIn = (month) => addDays(addMonths(`${month}-01`, 1), -1)
export const PAYDAY = paydayIn(TODAY.slice(0, 7))

export const payrollParts = [
  { id: 'base', label: 'Base pay' },
  { id: 'variable', label: 'Overtime and bonuses' },
  { id: 'benefits', label: 'Benefits' },
]

export const payrollByMonth = months.map((month, index) => {
  const people = headcountByMonth[index]
  const base = people * basePay[index]
  const variable = people * variablePay[index]
  const benefit = people * benefits[index]
  return { month, people, base, variable, benefits: benefit, total: base + variable + benefit }
})

// `payLevel` is each team's average cost relative to the others.
const teams = [
  { name: 'Engineering', people: 2140, payLevel: 1.32 },
  { name: 'Operations', people: 1980, payLevel: 0.82 },
  { name: 'Sales', people: 1420, payLevel: 1.02 },
  { name: 'Support', people: 1130, payLevel: 0.74 },
  { name: 'Finance', people: 540, payLevel: 1.1 },
  { name: 'Design', people: 526, payLevel: 1.14 },
  { name: 'People', people: 310, payLevel: 0.92 },
]
const totalWeight = teams.reduce((sum, team) => sum + team.people * team.payLevel, 0)

export const payrollByTeam = teams
  .map((team) => ({ ...team, cost: (payrollByMonth.at(-1).total * team.people * team.payLevel) / totalWeight }))
  .sort((a, b) => b.cost - a.cost)
