import { useState } from 'react'
import { Leave } from '../components/EmployeeViews'
import LeaveForm from '../components/LeaveForm'
import { cancelRequest, useHrm } from '../lib/store'
import { notify, notifyFailure } from '../lib/toast'

export default function MyLeave() {
  const { employees: [employee], requests, holidays } = useHrm()
  const [requesting, setRequesting] = useState(false)

  async function cancel({ id }) {
    try {
      await cancelRequest(id)
      notify('Request cancelled')
    } catch (error) {
      notifyFailure(error.message)
    }
  }

  return (
    <>
      <header className="page-header">
        <h1>Leave</h1>
        <button type="button" className="button button-primary" onClick={() => setRequesting(true)}>Request leave</button>
      </header>
      <section className="card">
        <Leave employee={employee} requests={requests} holidays={holidays} onCancel={cancel} />
      </section>
      {requesting && <LeaveForm employeeId={employee.id} own onClosed={() => setRequesting(false)} />}
    </>
  )
}
