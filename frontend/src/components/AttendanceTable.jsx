import { useState } from 'react'
import { TODAY } from '../data/hrmData'
import { addDays, duration, longDate, number, plural, shortDate, weekdayName } from '../lib/format'
import { useLimit, useRemote, useSettled } from '../lib/useRemote'
import EmployeePanel from './EmployeePanel'
import Icon from './Icon'
import Person from './Person'
import ShowMore from './ShowMore'
import Status from './Status'

const statuses = ['On time', 'Late', 'Absent', 'Half day']

// Who checked in and out on the chosen day.
export default function AttendanceTable() {
  const [date, setDate] = useState(TODAY)
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState('')
  const [selected, setSelected] = useState(null)
  const view = new URLSearchParams({ date, q: useSettled(query.trim()), status }).toString()
  const [limit, showMore] = useLimit(view)
  const { data, error, loading } = useRemote(`attendance?${view}&limit=${limit}`, { keep: true })
  const current = data?.date === date ? data : null // never another day's times
  const everyone = current && current.onTime + current.late + current.absent
  const searching = query.trim() !== ''

  return (
    <section className="card" aria-labelledby="check-ins">
      <header className="section-header">
        <h2 id="check-ins">Check-in and check-out</h2>
        <div className="month-nav">
          <button type="button" className="button" onClick={() => setDate(TODAY)}>Today</button>
          <button type="button" className="icon-button" aria-label="Previous day" onClick={() => setDate(addDays(date, -1))}><Icon name="left" /></button>
          <input type="date" className="date-picker" aria-label="Date" value={date} onChange={(event) => event.target.value && setDate(event.target.value)} />
          <button type="button" className="icon-button" aria-label="Next day" onClick={() => setDate(addDays(date, 1))}><Icon name="right" /></button>
        </div>
      </header>
      <p className="muted attendance-note" role="status">
        {weekdayName(date)}, {longDate(date)}{everyone > 0 && `: ${number(current.onTime)} on time, ${number(current.late)} late, ${number(current.absent)} absent${current.halfDay > 0 ? `, ${plural(current.halfDay, 'half day')}` : ''}`}
      </p>
      <div className="toolbar">
        <label className="search">
          <Icon name="search" size={16} />
          <input type="search" aria-label="Search by name" placeholder="Search by name" value={query} onChange={(event) => setQuery(event.target.value)} />
        </label>
        <select aria-label="Status" value={status} onChange={(event) => setStatus(event.target.value)}>
          <option value="">All statuses</option>
          {statuses.map((name) => <option key={name}>{name}</option>)}
        </select>
      </div>
      {error || !current ? <p className="muted panel-note" role="status">{error ?? 'Loading…'}</p> : current.total === 0 ? (
        <div className="empty">
          <h2>{searching || everyone > 0 ? 'No one matches' : 'No valid data'}</h2>
          <p className="muted">{searching || everyone > 0 ? 'Try a different name or status.' : `There are no check-ins for ${longDate(date)}. Choose another date.`}</p>
        </div>
      ) : (
        <table className="people attendance-table" aria-busy={loading}>
          <thead>
            <tr>
              <th scope="col">Name</th>
              <th scope="col">Check-in</th>
              <th scope="col">Check-out</th>
              <th scope="col" className="attendance-extra">Worked</th>
              <th scope="col" className="attendance-extra">Date</th>
              <th scope="col">Status</th>
            </tr>
          </thead>
          <tbody>
            {current.items.map((entry) => (
              <tr key={entry.employeeId}>
                <td><Person employee={{ ...entry, id: entry.employeeId, title: entry.department }} onOpen={() => setSelected({ id: entry.employeeId })} /></td>
                <td className="nowrap">{entry.checkIn ?? '–'}</td>
                <td className="nowrap">{entry.checkOut ?? '–'}</td>
                <td className="nowrap attendance-extra">{entry.workedSeconds == null ? '–' : duration(entry.workedSeconds)}</td>
                <td className="nowrap attendance-extra">{shortDate(entry.date)} {entry.date.slice(0, 4)}</td>
                <td><div className="badges"><Status>{entry.status}</Status>{entry.halfDay && <Status>Half day</Status>}</div></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {current && !error && <ShowMore shown={current.items.length} total={current.total} onMore={showMore} />}
      {selected && <EmployeePanel selected={selected} />}
    </section>
  )
}
