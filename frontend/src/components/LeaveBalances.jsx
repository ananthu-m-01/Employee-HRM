import { useState } from 'react'
import { TODAY } from '../data/hrmData'
import { number } from '../lib/format'
import { useRemote } from '../lib/useRemote'
import CompOffForm from './CompOffForm'
import Segmented from './Segmented'

const thisYear = Number(TODAY.slice(0, 4))
const years = [thisYear, thisYear + 1].map((year) => ({ id: year, label: String(year) }))

// Each kind of leave for one person: total = taken + available. Without an `employee` it is
// whoever is signed in. `canEdit` lets HR set that employee's comp off.
export default function LeaveBalances({ employee, canEdit = false }) {
  const [year, setYear] = useState(thisYear)
  const [compOff, setCompOff] = useState(null)
  const query = new URLSearchParams({ year, ...(employee ? { employeeId: employee.id } : {}) })
  const { path, data, error } = useRemote(`leaves?${query}`, { keep: true })
  // Never show one person's days under another's name while the next answer loads.
  const shown = path && new URLSearchParams(path.split('?')[1]).get('employeeId')
  const current = data && shown === (employee ? String(employee.id) : null) ? data : null

  return (
    <div className="leave-balances">
      <Segmented label="Year" options={years} value={year} onChange={setYear} />
      {error || !current ? <p className={error ? 'field-error' : 'muted'} role="status">{error ?? 'Loading…'}</p> : (
        <ul className="leave-cards">
          {current.balances.map((balance) => {
            const { kind, total, taken, waiting, left } = balance
            return (
              <li key={kind} className="leave-card">
                <header>
                  <h3>{kind}</h3>
                  {kind === 'Comp off' && employee && canEdit && <button type="button" className="link" aria-label="Edit comp off" onClick={() => setCompOff({ ...balance, year: current.year })}>Edit</button>}
                  {balance.calendarDays && <p className="muted">Includes weekends</p>}
                </header>
                <p className="leave-available"><strong>{number(left + waiting)}</strong> available</p>
                <span className="bar-track" aria-hidden="true"><span className="fill-1" style={{ width: `${total ? (taken / total) * 100 : 0}%` }} /></span>
                <dl>
                  <div><dt>Taken</dt><dd>{number(taken)}</dd></div>
                  <div><dt>Total</dt><dd>{number(total)}</dd></div>
                  {waiting > 0 && <div><dt>Requested</dt><dd>{number(waiting)}</dd></div>}
                </dl>
              </li>
            )
          })}
        </ul>
      )}
      {employee && !employee.gender && <p className="muted panel-note">{canEdit ? 'Add their gender in Edit' : 'Ask HR to add your gender'} to see paternity or maternity leave.</p>}
      {compOff && <CompOffForm employee={employee} balance={compOff} onClosed={() => setCompOff(null)} />}
    </div>
  )
}
