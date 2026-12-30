import { useEffect, useState } from 'react'
import { clock } from '../lib/format'

const RADIUS = 70
const LENGTH = 2 * Math.PI * RADIUS

// A circle that fills up to a full day. While someone is checked in it counts on from what
// the backend sent, so a wrong clock on their computer changes nothing.
export default function WorkRing({ today }) {
  const [passed, setPassed] = useState(0)
  useEffect(() => {
    const received = Date.now()
    const tick = () => setPassed(today.working ? Math.max(0, Math.floor((Date.now() - received) / 1000)) : 0)
    tick()
    const timer = today.working ? setInterval(tick, 1000) : undefined
    return () => clearInterval(timer)
  }, [today])

  const seconds = today.workedSeconds + passed
  const share = Math.min(1, seconds / today.fullDaySeconds)
  return (
    <div className="ring" data-working={today.working} data-full={share === 1}>
      <svg viewBox="0 0 160 160" aria-hidden="true">
        <circle cx="80" cy="80" r={RADIUS} className="ring-track" />
        {share > 0 && <circle cx="80" cy="80" r={RADIUS} className="ring-value" strokeDasharray={`${share * LENGTH} ${LENGTH}`} />}
      </svg>
      <div className="ring-label">
        <strong role="timer" aria-label="Time worked today">{clock(seconds)}</strong>
        <span className="muted">of {today.fullDaySeconds / 3600} hours</span>
      </div>
    </div>
  )
}
