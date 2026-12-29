import { useEffect, useRef, useState } from 'react'
import { getPersonAttendance } from '../data/attendance'
import { TODAY } from '../data/hrmData'
import { PAYDAY } from '../data/payroll'
import { dateRange, dayAndMonth, longDate, money, plural } from '../lib/format'
import { annualBalance } from '../lib/leaveRules'
import { updateEmployee, useHrm } from '../lib/store'
import { notify, notifyFailure } from '../lib/toast'
import Avatar from './Avatar'
import EmployeeForm from './EmployeeForm'
import Icon from './Icon'
import LeaveForm from './LeaveForm'
import OffboardForm from './OffboardForm'
import Segmented from './Segmented'
import Status from './Status'

const tabs = [{ id: 'profile', label: 'Profile' }, { id: 'leave', label: 'Leave' }, { id: 'attendance', label: 'Attendance' }, { id: 'pay', label: 'Pay' }]
const thisYear = Number(TODAY.slice(0, 4))

function Details({ items }) {
  return <dl className="details">{items.map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}</dl>
}

function Profile({ employee }) {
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

function Leave({ employee, requests, holidays }) {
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
              <Status>{request.status[0].toUpperCase() + request.status.slice(1)}</Status>
            </li>
          ))}
        </ul>
      )}
    </>
  )
}

function Attendance({ employee, requests }) {
  const days = getPersonAttendance(employee, requests)
  if (days.length === 0) return <p className="muted panel-note">Attendance starts on {longDate(employee.start)}.</p>
  const onTime = days.filter((day) => day.status === 'On time').length
  return (
    <>
      <p className="panel-note">On time <strong>{onTime}</strong> of the last {plural(days.length, 'working day')}</p>
      <Details items={days.map((day) => [day.title, <Status key={day.iso}>{day.status}</Status>])} />
    </>
  )
}

function Pay({ employee }) {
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

const views = { profile: Profile, leave: Leave, attendance: Attendance, pay: Pay }
const forms = { edit: EmployeeForm, leave: LeaveForm, offboard: OffboardForm }

// `selected` is { id }. The panel stays mounted after closing so it can slide
// out; passing a new object opens it again.
export default function EmployeePanel({ selected }) {
  const { employees, requests, holidays } = useHrm()
  const dialog = useRef(null)
  const [tab, setTab] = useState('profile')
  const [form, setForm] = useState(null)
  const employee = employees.find((person) => person.id === selected.id)

  useEffect(() => {
    if (dialog.current && !dialog.current.open) dialog.current.showModal()
    dialog.current?.scrollTo(0, 0)
  }, [selected])

  if (!employee) return null

  const close = () => dialog.current.close()
  const View = views[tab]
  const Form = forms[form]

  async function cancelOffboarding() {
    try {
      const undo = await updateEmployee(employee.id, { status: 'Active', lastDay: undefined })
      notify(`Offboarding cancelled for ${employee.name}`, undo)
    } catch (error) {
      notifyFailure(error.message)
    }
  }

  return (
    <>
      {/* A click on the dialog element itself is a click on its backdrop. */}
      <dialog ref={dialog} className="panel" aria-labelledby="panel-name" onClick={(event) => event.target === dialog.current && close()}>
        <div className="panel-body">
          <button type="button" className="icon-button panel-close" aria-label="Close" onClick={close}><Icon name="close" /></button>
          <Avatar name={employee.name} large />
          <h2 id="panel-name">{employee.name}</h2>
          <p className="muted">{employee.title}</p>
          <p><a className="link" href={`mailto:${employee.email}`}>{employee.email}</a></p>
          <div className="panel-actions">
            <button type="button" className="button button-primary" onClick={() => setForm('edit')}>Edit</button>
            <button type="button" className="button" onClick={() => setForm('leave')}>Request leave</button>
            {employee.status === 'Offboarding'
              ? <button type="button" className="button" onClick={cancelOffboarding}>Cancel offboarding</button>
              : <button type="button" className="button" onClick={() => setForm('offboard')}>Offboard</button>}
          </div>
          <Segmented label="Employee details" options={tabs} value={tab} onChange={setTab} />
          <View employee={employee} requests={requests} holidays={holidays} />
        </div>
      </dialog>
      {Form && <Form employee={employee} employeeId={employee.id} onClosed={() => setForm(null)} />}
    </>
  )
}
