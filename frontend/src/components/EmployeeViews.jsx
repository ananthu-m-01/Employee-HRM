import { TODAY } from '../data/hrmData'
import { PAYDAY } from '../data/payroll'
import { dateRange, dayAndMonth, longDate, money, plural } from '../lib/format'
import { annualBalance } from '../lib/leaveRules'
import Status from './Status'

// One person's details, shown in HR's side panel and on the employee's own pages.
const thisYear = Number(TODAY.slice(0, 4))

export function Details({ items }) {
  return <dl className="details">{items.map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}</dl>
}

export function Profile({ employee }) {
  return (
    <Details
      items={[
        ['Status', <Status key="status">{employee.status}</Status>],
        ['Department', employee.department],
        ['Lead', employee.lead],
        ['Location', employee.location],
        ['Working format', employee.format],
        ['Contract', employee.type],
        [employee.start > TODAY ? 'Starts' : 'Started', longDate(employee.start)],
        ...(employee.birthday ? [['Birthday', dayAndMonth(employee.birthday)]] : []),
        ...(employee.lastDay ? [['Last working day', longDate(employee.lastDay)]] : []),
      ]}
    />
  )
}

// `onCancel` adds a button to requests that are still waiting.
export function Leave({ employee, requests, holidays, onCancel }) {
  const { total, used, left } = annualBalance(employee, thisYear, requests, holidays)
  const own = requests.filter((request) => request.employeeId === employee.id).sort((a, b) => b.from.localeCompare(a.from))
  return (
    <>
      <div className="balance">
        <p><strong>{left}</strong> of {plural(total, 'annual leave day')} left in {thisYear}</p>
        <span className="bar-track"><span className="fill-1" style={{ width: `${total ? Math.min(100, (used / total) * 100) : 0}%` }} /></span>
      </div>
      {own.length === 0 ? <p className="muted panel-note">No leave requests yet.</p> : (
        <ul className="rows">
          {own.map((request) => (
            <li key={request.id} className="row">
              <div className="row-main">
                <p className="row-title">{request.kind}</p>
                <p className="muted">{dateRange(request.from, request.to)} ({plural(request.days, 'day')})</p>
              </div>
              {onCancel && request.status === 'pending' && <button type="button" className="button" onClick={() => onCancel(request)}>Cancel request</button>}
              <Status>{request.status[0].toUpperCase() + request.status.slice(1)}</Status>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}

export function Pay({ employee }) {
  return (
    <Details
      items={[
        ['Monthly base pay', money(employee.salary)],
        ['Yearly base pay', money(employee.salary * 12)],
        ...(employee.start <= PAYDAY ? [['Next payday', longDate(PAYDAY)]] : []),
      ]}
    />
  )
}
