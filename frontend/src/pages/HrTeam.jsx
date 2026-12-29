import Person from '../components/Person'
import { longDate, number } from '../lib/format'
import { useRemote } from '../lib/useRemote'

export default function HrTeam() {
  const { data, error } = useRemote('hr-team', { keep: true })

  return (
    <>
      <header className="page-header">
        <h1>HR team</h1>
        <p className="muted" role="status">{data && `${number(data.length)} people`}</p>
      </header>
      <section className="card">
        {error || !data ? <p className="muted panel-note" role="status">{error ?? 'Loading…'}</p> : (
          <table className="people">
            <thead>
              <tr>
                <th>Name</th>
                <th>Country</th>
                <th className="hide-tablet">City</th>
                <th className="hide-tablet">Email</th>
                <th>Reports to</th>
                <th className="hide-tablet">Started</th>
                <th className="numeric">Employees</th>
              </tr>
            </thead>
            <tbody>
              {data.map((person) => (
                <tr key={person.id}>
                  <td><Person employee={person} /></td>
                  <td>{person.country ?? 'All countries'}</td>
                  <td className="hide-tablet">{person.city}</td>
                  <td className="hide-tablet"><a className="link" href={`mailto:${person.email}`}>{person.email}</a></td>
                  <td>{person.reportsTo ?? '–'}</td>
                  <td className="hide-tablet nowrap">{longDate(person.start)}</td>
                  <td className="numeric"><strong>{number(person.employees)}</strong></td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  )
}
