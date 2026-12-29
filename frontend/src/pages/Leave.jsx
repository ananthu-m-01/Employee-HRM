import { useState } from 'react'
import EmployeePicker from '../components/EmployeePicker'
import { Leave as PersonLeave } from '../components/EmployeeViews'
import Field from '../components/Field'
import LeaveBalances from '../components/LeaveBalances'
import LeaveForm from '../components/LeaveForm'
import LeaveRequests from '../components/LeaveRequests'
import LeaveTimeline from '../components/LeaveTimeline'
import { TODAY } from '../data/hrmData'
import { cancelLeave } from '../lib/cancelLeave'
import { useSession } from '../lib/session'
import { useHrm } from '../lib/store'
import { useRemote } from '../lib/useRemote'

export default function Leave() {
  const { requests } = useHrm()
  const [requesting, setRequesting] = useState(null) // 'own' or 'employee' while the form is open
  const [employee, setEmployee] = useState(null)
  const { account } = useSession()
  // The first HR login isn't an employee, so it has no leave to request.
  const { data: me } = useRemote(account.employeeId ? `employees/${account.employeeId}` : null)
  const person = employee ?? me
  const own = person?.id === account.employeeId
  const away = requests.filter((request) => request.status === 'approved' && request.from <= TODAY && request.to >= TODAY).length
  return (
    <>
      <header className="page-header">
        <h1>Leave</h1>
        <p className="muted">{away} away today</p>
        <button type="button" className="button button-primary" onClick={() => setRequesting('employee')}>Request for an employee</button>
      </header>
      <div className="board">
        <section className="card">
          <header className="section-header">
            <h2>{employee && !own ? `${employee.name}’s leave` : 'My leave'}</h2>
            {me && (own || !employee) && <button type="button" className="button" onClick={() => setRequesting('own')}>Request my leave</button>}
          </header>
          <div className="fields leave-lookup">
            <Field label="Look up an employee" hint={employee ? 'Clear the name to go back to your own leave.' : undefined} wide>
              {(props) => <EmployeePicker control={props} onPick={setEmployee} />}
            </Field>
          </div>
          {person
            ? <PersonLeave employee={person} requests={requests} canEdit={!own} onCancel={own ? cancelLeave : undefined} />
            : !account.employeeId && <LeaveBalances />}
        </section>
        <section className="card">
          <header className="section-header"><h2>To review</h2></header>
          <LeaveRequests />
        </section>
      </div>
      <section className="card">
        <header className="section-header">
          <h2>Who’s away</h2>
          <ul className="legend">
            <li><span className="key fill-1" />Approved</li>
            <li><span className="key key-pending" />Pending</li>
          </ul>
        </header>
        <LeaveTimeline requests={requests} />
      </section>
      {requesting === 'employee' && <LeaveForm onClosed={() => setRequesting(null)} />}
      {requesting === 'own' && <LeaveForm employee={me} own onClosed={() => setRequesting(null)} />}
    </>
  )
}
