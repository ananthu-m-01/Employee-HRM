import { TODAY } from '../data/hrmData'
import { addDays, dateRange, daysBetween, isWeekend, parseDay, shortDate, weekdayLetter } from '../lib/format'

const START = addDays(TODAY, -((parseDay(TODAY).getUTCDay() + 6) % 7)) // this week's Monday
const DAYS = 28
const days = Array.from({ length: DAYS }, (_, index) => addDays(START, index))
const END = days.at(-1)

export default function LeaveTimeline({ requests }) {
  const rows = requests
    .filter((request) => request.status !== 'declined' && request.from <= END && request.to >= START)
    .sort((a, b) => a.from.localeCompare(b.from))

  return (
    <div className="scroller" tabIndex={0} role="region" aria-label="Leave calendar">
      <div className="timeline" style={{ '--days': DAYS }}>
        <div className="timeline-row timeline-head" aria-hidden="true">
          <span />
          {days.map((day) => (
            <span key={day} className={day === TODAY ? 'today' : isWeekend(day) ? 'weekend' : undefined}>
              <small>{weekdayLetter(day)}</small>{parseDay(day).getUTCDate()}
            </span>
          ))}
        </div>
        <ul>
          {rows.map(({ id, person, kind, from, to, status }) => {
            const first = Math.max(0, daysBetween(START, from))
            const last = Math.min(DAYS - 1, daysBetween(START, to))
            return (
              <li key={id} className="timeline-row">
                <span className="timeline-name">{person.name}</span>
                <span
                  className={`timeline-bar${status === 'pending' ? ' timeline-pending' : ''}`}
                  style={{ gridColumn: `${first + 2} / ${last + 3}` }}
                  title={`${kind}, ${dateRange(from, to)}`}
                >
                  <span>{kind}</span>
                  <span className="sr-only">, {shortDate(from)} to {shortDate(to)}, {status}</span>
                </span>
              </li>
            )
          })}
        </ul>
      </div>
    </div>
  )
}
