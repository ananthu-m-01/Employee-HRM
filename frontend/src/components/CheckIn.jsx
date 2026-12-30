import { useRef, useState } from 'react'
import { duration, longDate, weekdayName } from '../lib/format'
import { recordAttendance } from '../lib/store'
import { useRemote } from '../lib/useRemote'
import Icon from './Icon'
import Status from './Status'
import WorkRing from './WorkRing'

// So a double click doesn't check someone in and straight out again.
const PAUSE = 1000

function hint({ times, working, halfDay, workedSeconds, fullDaySeconds }) {
  if (times.length === 0) return `Check in by 09:20 to be on time. A full day is at least ${fullDaySeconds / 3600} hours.`
  if (working) return 'You’re checked in. Check out whenever you take a break or finish.'
  if (halfDay) return `${duration(Math.ceil((fullDaySeconds - workedSeconds) / 60) * 60)} more for a full day. Check in again to carry on.`
  return 'That’s a full day. You can still check in again.'
}

// Checking yourself in and out, any number of times a day. The backend decides the date and time.
export default function CheckIn({ location }) {
  const { data: today, error } = useRemote('attendance/today', { keep: true })
  const [saving, setSaving] = useState(false)
  const [failure, setFailure] = useState(null)
  const busy = useRef(false) // `saving` alone lets a second click in before the page redraws

  async function record() {
    if (busy.current) return
    busy.current = true
    setSaving(true)
    setFailure(null)
    try {
      await recordAttendance(today.working ? 'check-out' : 'check-in')
    } catch (problem) {
      setFailure(problem.message)
    }
    setTimeout(() => {
      busy.current = false
      setSaving(false)
    }, PAUSE)
  }

  return (
    <section className="card" aria-labelledby="check-in">
      <header className="section-header">
        <div>
          <h2 id="check-in">Today’s attendance</h2>
          {today && <p className="muted">{weekdayName(today.date)}, {longDate(today.date)}</p>}
        </div>
        {today?.status && <div className="badges"><Status>{today.status}</Status>{today.halfDay && <Status>Half day</Status>}</div>}
      </header>
      {!today ? <p className="muted panel-note" role="status">{error ?? 'Loading…'}</p> : (
        <div className="check-in">
          <WorkRing today={today} />
          <div className="check-in-details">
            <button type="button" className={today.working ? 'button' : 'button button-primary'} aria-disabled={saving} onClick={record}>
              <Icon name={today.working ? 'exit' : 'check'} size={16} />
              {today.working ? 'Check out' : 'Check in'}
            </button>
            <p className="muted" role="status">{hint(today)}</p>
            {failure && <p className="field-error" role="alert">{failure}</p>}
            {today.times.length > 0 && (
              <ol className="times" aria-label="Today’s check-ins and check-outs">
                {today.times.map((time, index) => <li key={index}>{time.in} – {time.out ?? 'now'}</li>)}
              </ol>
            )}
            <p className="muted times-place">Times are local to {location}.</p>
          </div>
        </div>
      )}
    </section>
  )
}
