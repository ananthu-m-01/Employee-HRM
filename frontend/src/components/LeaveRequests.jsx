import { useRef, useState } from 'react'
import { dateRange, plural } from '../lib/format'
import { teammatesAway, toReview } from '../lib/leaveRules'
import { useSession } from '../lib/session'
import { decideRequest, useHrm } from '../lib/store'
import { notify, notifyFailure } from '../lib/toast'
import Avatar from './Avatar'

// The requests still waiting for a decision.
export default function LeaveRequests() {
  const { requests } = useHrm()
  const { account } = useSession()
  const list = useRef(null)
  const [deciding, setDeciding] = useState(false)
  const pending = toReview(requests, account).sort((a, b) => a.from.localeCompare(b.from))

  async function decide({ id, person }, status) {
    if (deciding) return
    setDeciding(true)
    try {
      const undo = await decideRequest(id, status)
      notify(`${person.name}’s leave ${status}`, undo)
      const next = list.current ?? document.querySelector('main') // the button that had focus has gone
      next.focus()
    } catch (error) {
      notifyFailure(error.message)
    }
    setDeciding(false)
  }

  return (
    <div ref={list} className="requests" tabIndex={-1} role="group" aria-label="Requests to review">
      {pending.length === 0 ? <p className="muted panel-note">Nothing to review.</p> : (
        <ul className="rows">
          {pending.map((request) => {
            const { id, person, kind, from, to, days, reason } = request
            const away = teammatesAway(request, person, requests)
            return (
              <li key={id} className="row">
                <Avatar name={person.name} />
                <div className="row-main">
                  <p className="row-title">{person.name}</p>
                  <p className="muted">{kind}, {dateRange(from, to)} ({plural(days, 'day')})</p>
                  {reason && <p className="muted reason">{reason}</p>}
                  {away.length > 0 && <p className="row-warning">Also away: {away.join(', ')}</p>}
                </div>
                <div className="row-actions">
                  <button type="button" className="button" aria-label={`Decline ${person.name}’s request`} onClick={() => decide(request, 'declined')}>Decline</button>
                  <button type="button" className="button button-primary" aria-label={`Approve ${person.name}’s request`} onClick={() => decide(request, 'approved')}>Approve</button>
                </div>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
