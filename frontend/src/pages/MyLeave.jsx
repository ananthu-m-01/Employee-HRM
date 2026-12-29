import { useState } from 'react'
import { Leave } from '../components/EmployeeViews'
import LeaveForm from '../components/LeaveForm'
import { cancelLeave } from '../lib/cancelLeave'
import { useHrm } from '../lib/store'

export default function MyLeave() {
  const { me: employee, requests } = useHrm()
  const [requesting, setRequesting] = useState(false)

  return (
    <>
      <header className="page-header">
        <h1>Leave</h1>
        <button type="button" className="button button-primary" onClick={() => setRequesting(true)}>Request leave</button>
      </header>
      <section className="card">
        <Leave employee={employee} requests={requests} onCancel={cancelLeave} />
      </section>
      {requesting && <LeaveForm employee={employee} own onClosed={() => setRequesting(false)} />}
    </>
  )
}
