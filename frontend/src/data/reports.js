import { addDays } from '../lib/format'
import { TODAY } from './hrmData'

const [year, month] = TODAY.split('-').map(Number)
const monthEdge = (index, day) => new Date(Date.UTC(year, index, day)).toISOString().slice(0, 10)
const quarterStart = Math.floor((month - 1) / 3) * 3

export const reportPeriods = [
  { id: 'all', label: 'All dates' },
  { id: 'month', label: 'This month', from: monthEdge(month - 1, 1), to: monthEdge(month, 0) },
  { id: 'quarter', label: 'This quarter', from: monthEdge(quarterStart, 1), to: monthEdge(quarterStart + 3, 0) },
  { id: 'year', label: 'This year', from: `${year}-01-01`, to: `${year}-12-31` },
  { id: 'next', label: 'Next 30 days', from: TODAY, to: addDays(TODAY, 30) },
]

// The backend works these out (backend/.../service/report/Report.java). `dated` ones can be limited to a period.
export const reports = [
  { id: 'employees', icon: 'employees', label: 'Employees', note: 'Everyone, with role and contract' },
  { id: 'leave', icon: 'leave', label: 'Leave requests', note: 'Dates, type and decision', dated: true },
  { id: 'balances', icon: 'calendar', label: 'Leave balances', note: `Annual leave used and left in ${year}` },
  { id: 'movement', icon: 'joined', label: 'Joiners and leavers', note: 'Start dates and last working days', dated: true },
  { id: 'attendance', icon: 'attendance', label: 'Attendance', note: 'Each person’s last 10 working days' },
  { id: 'pay', icon: 'payroll', label: 'Base pay', note: 'Monthly and yearly pay per person' },
]
