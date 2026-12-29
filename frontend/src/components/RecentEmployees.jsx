import { useState } from 'react'
import { shortDate } from '../lib/format'
import { useHrm } from '../lib/store'
import EmployeePanel from './EmployeePanel'
import Person from './Person'
import Status from './Status'

export default function RecentEmployees() {
  const { employees } = useHrm()
  const [selected, setSelected] = useState(null)
  const recent = [...employees].sort((a, b) => b.start.localeCompare(a.start)).slice(0, 5)
  return (
    <section className="card">
      <header className="section-header">
        <h2>Newest employees</h2>
        <a className="button" href="#/employees">View all</a>
      </header>
      <table className="people">
        <thead><tr><th>Employee</th><th>Contract</th><th>Lead</th><th>Started</th><th>Status</th></tr></thead>
        <tbody>
          {recent.map((employee) => (
            <tr key={employee.id}>
              <td><Person employee={employee} onOpen={() => setSelected({ id: employee.id })} /></td>
              <td>{employee.type}</td>
              <td>{employee.lead}</td>
              <td className="nowrap">{shortDate(employee.start)}</td>
              <td><Status>{employee.status}</Status></td>
            </tr>
          ))}
        </tbody>
      </table>
      {selected && <EmployeePanel selected={selected} />}
    </section>
  )
}
