import { useEffect, useRef, useState } from 'react'
import { getPersonAttendance } from '../data/attendance'
import { longDate, plural } from '../lib/format'
import { useSession } from '../lib/session'
import { updateEmployee, useHrm } from '../lib/store'
import { useRemote } from '../lib/useRemote'
import { notify, notifyFailure } from '../lib/toast'
import Avatar from './Avatar'
import EmployeeForm from './EmployeeForm'
import { Details, Leave, Pay, Profile } from './EmployeeViews'
import Icon from './Icon'
import LeaveForm from './LeaveForm'
import LoginForm from './LoginForm'
import OffboardForm from './OffboardForm'
import Segmented from './Segmented'
import Status from './Status'

const tabs = [{ id: 'profile', label: 'Profile' }, { id: 'leave', label: 'Leave' }, { id: 'attendance', label: 'Attendance' }, { id: 'pay', label: 'Pay' }]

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

const views = { profile: Profile, leave: Leave, attendance: Attendance, pay: Pay }
const forms = { edit: EmployeeForm, leave: LeaveForm, offboard: OffboardForm, login: LoginForm }

// `selected` is { id }. The panel stays mounted after closing so it can slide
// out; passing a new object opens it again.
export default function EmployeePanel({ selected }) {
  const { requests } = useHrm()
  const { account } = useSession()
  const dialog = useRef(null)
  const [tab, setTab] = useState('profile')
  const [form, setForm] = useState(null)
  const { data: employee } = useRemote(`employees/${selected.id}`)
  const loaded = employee?.id

  useEffect(() => {
    if (dialog.current && !dialog.current.open) dialog.current.showModal()
    dialog.current?.scrollTo(0, 0)
  }, [selected, loaded])

  if (!employee) return null

  const close = () => dialog.current.close()
  const View = views[tab]
  const Form = forms[form]

  async function cancelOffboarding() {
    try {
      const undo = await updateEmployee(employee, { status: 'Active', lastDay: undefined })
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
            <button type="button" className="button" onClick={() => setForm('login')}>Login</button>
          </div>
          <Segmented label="Employee details" options={tabs} value={tab} onChange={setTab} />
          <View employee={employee} requests={requests} canEdit={employee.id !== account.employeeId} />
        </div>
      </dialog>
      {/* One form may still be fading out when the next opens, so each clears only itself. */}
      {Form && <Form employee={employee} onClosed={() => setForm((open) => (open === form ? null : open))} />}
    </>
  )
}
