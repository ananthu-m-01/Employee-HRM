import { useRef } from 'react'
import { flushSync } from 'react-dom'
import { TODAY } from '../data/hrmData'
import { addDays, addMonths, isWeekend, longDate, monthName, parseDay, weekdayName } from '../lib/format'
import Icon from './Icon'

const steps = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 }

// The month's name with buttons to move through the months.
export function MonthHeader({ day, onDay }) {
  return (
    <header className="section-header">
      <h2 className="month-name" aria-live="polite">{monthName(day)}</h2>
      <div className="month-nav">
        <button type="button" className="button" onClick={() => onDay(TODAY)}>Today</button>
        <button type="button" className="icon-button" aria-label="Previous month" onClick={() => onDay(addMonths(day, -1))}><Icon name="left" /></button>
        <button type="button" className="icon-button" aria-label="Next month" onClick={() => onDay(addMonths(day, 1))}><Icon name="right" /></button>
      </div>
    </header>
  )
}

// The month `day` is in. `layout(week)` gives the bars to draw and how many more each day has,
// `describe(iso)` says what is on a day, and `isOff(iso)` whether to tint it as a holiday.
export default function Month({ day, onDay, weeks, layout, describe, isOff }) {
  const grid = useRef(null)

  function handleKey(event) {
    const next = event.key in steps ? addDays(day, steps[event.key])
      : event.key === 'PageUp' ? addMonths(day, -1)
      : event.key === 'PageDown' ? addMonths(day, 1) : null
    if (!next) return
    event.preventDefault()
    flushSync(() => onDay(next)) // the new day may be in a month that isn't drawn yet
    grid.current.querySelector(`[data-day="${next}"]`).focus()
  }

  return (
    <div ref={grid} className="month" role="group" aria-label={`${monthName(day)}. Use the arrow keys to move between days.`} onKeyDown={handleKey}>
      <div className="week-head" aria-hidden="true">{weeks[0].map((iso) => <span key={iso}>{weekdayName(iso)}</span>)}</div>
      {weeks.map((week) => {
        const { bars, hidden: more } = layout(week)
        return (
          <div key={week[0]} className="week">
            {week.map((iso, index) => (
              <button
                key={iso}
                type="button"
                data-day={iso}
                className={`day${iso.slice(0, 7) === day.slice(0, 7) ? '' : ' day-outside'}${isWeekend(iso) ? ' day-weekend' : ''}${isOff(iso) ? ' day-holiday' : ''}`}
                style={{ gridColumn: index + 1 }}
                tabIndex={iso === day ? 0 : -1}
                aria-pressed={iso === day}
                aria-current={iso === TODAY ? 'date' : undefined}
                aria-label={`${longDate(iso)}, ${describe(iso)}`}
                onClick={() => onDay(iso)}
              >
                <span className="day-number">{parseDay(iso).getUTCDate()}</span>
                {more[index] > 0 && <span className="day-more">+{more[index]}</span>}
              </button>
            ))}
            {bars.map(({ event, first, last, row, startsHere, endsHere }) => (
              <span
                key={event.id}
                aria-hidden="true"
                className={`event event-${event.kind}${event.pending ? ' event-pending' : ''}${startsHere ? '' : ' event-before'}${endsHere ? '' : ' event-after'}`}
                style={{ gridColumn: `${first + 1} / ${last + 2}`, gridRow: row + 2 }}
              >
                {event.label}
              </span>
            ))}
          </div>
        )
      })}
    </div>
  )
}
