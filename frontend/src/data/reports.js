import { addDays, money, number, percent, plural } from '../lib/format'
import { annualBalance } from '../lib/leaveRules'
import { getPersonAttendance } from './attendance'
import { TODAY } from './hrmData'

const [year, month] = TODAY.split('-').map(Number)
const monthEdge = (index, day) => new Date(Date.UTC(year, index, day)).toISOString().slice(0, 10)
const quarterStart = Math.floor((month - 1) / 3) * 3

export const reportPeriods = [
  { id: 'all', label: 'All dates', from: '0000-01-01', to: '9999-12-31' },
  { id: 'month', label: 'This month', from: monthEdge(month - 1, 1), to: monthEdge(month, 0) },
  { id: 'quarter', label: 'This quarter', from: monthEdge(quarterStart, 1), to: monthEdge(quarterStart + 3, 0) },
  { id: 'year', label: 'This year', from: `${year}-01-01`, to: `${year}-12-31` },
  { id: 'next', label: 'Next 30 days', from: TODAY, to: addDays(TODAY, 30) },
]

const total = (rows, field) => rows.reduce((sum, row) => sum + row[field], 0)
const count = (rows, field, value) => rows.filter((row) => row[field] === value).length
const capital = (text) => text[0].toUpperCase() + text.slice(1)
const onTimeRate = (rows) => {
  const worked = total(rows, 'onTime') + total(rows, 'late') + total(rows, 'absent')
  return worked ? (total(rows, 'onTime') / worked) * 100 : 0
}

const person = [{ id: 'name', label: 'Employee' }, { id: 'department', label: 'Department' }]

// Each report turns the saved data into rows. `columns` drive both the preview and
// the file; `figures` are the headlines; `measure` is what is compared by department.
export const reports = [
  {
    id: 'employees', icon: 'employees', label: 'Employees', note: 'Everyone, with role and contract',
    columns: [
      ...person, { id: 'title', label: 'Job title' }, { id: 'lead', label: 'Lead' }, { id: 'location', label: 'Location' },
      { id: 'type', label: 'Contract' }, { id: 'format', label: 'Working format' }, { id: 'status', label: 'Status', type: 'status' },
      { id: 'start', label: 'Start date', type: 'date' }, { id: 'lastDay', label: 'Last working day', type: 'date' }, { id: 'email', label: 'Email' },
    ],
    rows: ({ employees }) => employees,
    figures: (rows) => [['Employees', number(rows.length)], ['Onboarding', number(count(rows, 'status', 'Onboarding'))], ['Offboarding', number(count(rows, 'status', 'Offboarding'))]],
    measure: { label: 'Employees by department', value: (rows) => rows.length, format: number },
  },
  {
    id: 'leave', icon: 'leave', label: 'Leave requests', note: 'Dates, type and decision', dated: true,
    columns: [
      ...person, { id: 'kind', label: 'Type' }, { id: 'from', label: 'First day', type: 'date' }, { id: 'to', label: 'Last day', type: 'date' },
      { id: 'days', label: 'Working days', type: 'number' }, { id: 'status', label: 'Status', type: 'status' }, { id: 'reason', label: 'Reason' },
    ],
    rows: ({ requests }, period) => requests
      .filter((request) => request.from <= period.to && request.to >= period.from)
      .map((request) => ({
        id: request.id, name: request.person.name, department: request.person.department, kind: request.kind, from: request.from, to: request.to,
        days: request.days, status: capital(request.status), reason: request.reason,
      }))
      .sort((a, b) => a.from.localeCompare(b.from)),
    figures: (rows) => [['Requests', number(rows.length)], ['Approved', number(count(rows, 'status', 'Approved'))], ['Pending', number(count(rows, 'status', 'Pending'))]],
    measure: { label: 'Working days by department', value: (rows) => total(rows, 'days'), format: number },
  },
  {
    id: 'balances', icon: 'calendar', label: 'Leave balances', note: `Annual leave used and left in ${year}`,
    columns: [...person, { id: 'allowance', label: 'Allowance', type: 'number' }, { id: 'used', label: 'Used or booked', type: 'number' }, { id: 'left', label: 'Left', type: 'number' }],
    rows: ({ employees, requests, holidays }) => employees.map((employee) => {
      const balance = annualBalance(employee, year, requests, holidays)
      return { id: employee.id, name: employee.name, department: employee.department, allowance: balance.total, used: balance.used, left: balance.left }
    }),
    figures: (rows) => [['Days left', number(total(rows, 'left'))], ['Used or booked', number(total(rows, 'used'))], ['Average left', rows.length ? (total(rows, 'left') / rows.length).toFixed(1) : '0']],
    measure: { label: 'Days left by department', value: (rows) => total(rows, 'left'), format: number },
  },
  {
    id: 'movement', icon: 'joined', label: 'Joiners and leavers', note: 'Start dates and last working days', dated: true,
    columns: [...person, { id: 'title', label: 'Job title' }, { id: 'change', label: 'Change' }, { id: 'date', label: 'Date', type: 'date' }],
    rows: ({ employees }, period) => employees
      .flatMap((employee) => [
        { ...employee, id: `${employee.id}-joined`, change: 'Joiner', date: employee.start },
        ...(employee.lastDay ? [{ ...employee, id: `${employee.id}-left`, change: 'Leaver', date: employee.lastDay }] : []),
      ])
      .filter((row) => row.date >= period.from && row.date <= period.to)
      .sort((a, b) => b.date.localeCompare(a.date)),
    figures: (rows) => [['Joiners', number(count(rows, 'change', 'Joiner'))], ['Leavers', number(count(rows, 'change', 'Leaver'))]],
    measure: { label: 'Changes by department', value: (rows) => rows.length, format: number },
  },
  {
    id: 'attendance', icon: 'attendance', label: 'Attendance', note: 'Each person’s last 10 working days',
    columns: [
      ...person, { id: 'onTime', label: 'On time', type: 'number' }, { id: 'late', label: 'Late', type: 'number' }, { id: 'absent', label: 'Absent', type: 'number' }, { id: 'onLeave', label: 'On leave', type: 'number' },
    ],
    rows: ({ employees, requests }) => employees.map((employee) => {
      const days = getPersonAttendance(employee, requests)
      return {
        id: employee.id, name: employee.name, department: employee.department,
        onTime: count(days, 'status', 'On time'), late: count(days, 'status', 'Late'), absent: count(days, 'status', 'Absent'), onLeave: count(days, 'status', 'On leave'),
      }
    }),
    figures: (rows) => [['On time', percent(onTimeRate(rows), 1)], ['Late', plural(total(rows, 'late'), 'day')], ['Absent', plural(total(rows, 'absent'), 'day')]],
    measure: { label: 'On time by department', value: onTimeRate, format: (value) => percent(value) },
  },
  {
    id: 'pay', icon: 'payroll', label: 'Base pay', note: 'Monthly and yearly pay per person',
    columns: [...person, { id: 'title', label: 'Job title' }, { id: 'salary', label: 'Monthly (USD)', type: 'money' }, { id: 'yearly', label: 'Yearly (USD)', type: 'money' }],
    rows: ({ employees }) => employees.map((employee) => ({ ...employee, yearly: employee.salary * 12 })),
    figures: (rows) => [['Monthly total', money(total(rows, 'salary'))], ['Yearly total', money(total(rows, 'yearly'))], ['Average monthly', money(rows.length ? total(rows, 'salary') / rows.length : 0)]],
    measure: { label: 'Monthly pay by department', value: (rows) => total(rows, 'salary'), format: money },
  },
]

export function runReport(report, data, { department, period }) {
  const rows = report.rows(data, reportPeriods.find((item) => item.id === (report.dated ? period : 'all')))
    .filter((row) => !department || row.department === department)
  const names = [...new Set(rows.map((row) => row.department))]
  return {
    rows,
    figures: report.figures(rows),
    breakdown: names
      .map((name) => ({ name, value: report.measure.value(rows.filter((row) => row.department === name)) }))
      .sort((a, b) => b.value - a.value || a.name.localeCompare(b.name)),
  }
}

export const reportFile = (report, rows) => [
  report.columns.map((column) => column.label),
  ...rows.map((row) => report.columns.map((column) => row[column.id])),
]
