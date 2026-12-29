import { employeeStatus, headcountByMonth, joined, seedEmployees, TODAY, workingFormat } from './hrmData'

// The company totals are sample figures, and the employee list is a sample of
// that company. Changes made to the list are added on top of the totals.
export function getWorkforce(employees) {
  const started = employees.filter((employee) => employee.start <= TODAY)
  const extra = (matches) => started.filter(matches).length - seedEmployees.filter(matches).length
  const withExtra = (items, field) => items.map((item) => ({ ...item, count: item.count + extra((employee) => employee[field] === item.label) }))
  const lastPlus = (values, more) => [...values.slice(0, -1), values.at(-1) + more]
  const byMonth = lastPlus(headcountByMonth, extra(() => true))
  return {
    headcount: byMonth.at(-1),
    headcountByMonth: byMonth,
    joined: lastPlus(joined, extra((employee) => employee.start.startsWith(TODAY.slice(0, 7)))),
    workingFormat: withExtra(workingFormat, 'format'),
    employeeStatus: withExtra(employeeStatus, 'type'),
  }
}
