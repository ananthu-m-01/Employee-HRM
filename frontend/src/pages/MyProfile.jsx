import CheckIn from '../components/CheckIn'
import { Pay, Profile } from '../components/EmployeeViews'
import { useHrm } from '../lib/store'

// What an employee sees about themselves. The backend sends them no one else.
export default function MyProfile() {
  const employee = useHrm().me
  return (
    <>
      <header className="page-header">
        <h1>{employee.name}</h1>
        <p className="muted">{employee.title}</p>
      </header>
      <CheckIn location={employee.location} />
      <div className="board board-even">
        <section className="card">
          <header className="section-header"><h2>Profile</h2></header>
          <Profile employee={employee} />
        </section>
        <section className="card">
          <header className="section-header"><h2>Pay</h2></header>
          <Pay employee={employee} />
        </section>
      </div>
      <p className="muted page-note">Something wrong or out of date? Ask HR to change it.</p>
    </>
  )
}
