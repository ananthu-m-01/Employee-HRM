import { useState } from 'react'
import LeaveForm from '../components/LeaveForm'
import LeaveRequests from '../components/LeaveRequests'
import LeaveTimeline from '../components/LeaveTimeline'
import { TODAY } from '../data/hrmData'
import { leaveTaken } from '../data/leave'
import { useHrm } from '../lib/store'

const longest = Math.max(...leaveTaken.map((item) => item.days))

export default function Leave() {
  const { requests } = useHrm()
  const [requesting, setRequesting] = useState(false)
  const away = requests.filter((request) => request.status === 'approved' && request.from <= TODAY && request.to >= TODAY).length
  return (
    <>
      <header className="page-header">
        <h1>Leave</h1>
        <p className="muted">{away} away today</p>
        <button type="button" className="button button-primary" onClick={() => setRequesting(true)}>Request leave</button>
      </header>
      <div className="board">
        <section className="card">
          <header className="section-header"><h2>To review</h2></header>
          <LeaveRequests />
        </section>
        <section className="card">
          <header className="section-header"><h2>Average days taken, 2026</h2></header>
          <ul className="bars">
            {leaveTaken.map((item) => (
              <li key={item.label}>
                <span>{item.label}</span>
                <strong>{item.days.toFixed(1)}</strong>
                <span className="bar-track"><span className="fill-1" style={{ width: `${(item.days / longest) * 100}%` }} /></span>
              </li>
            ))}
          </ul>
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
      {requesting && <LeaveForm onClosed={() => setRequesting(false)} />}
    </>
  )
}
