import { useMemo, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import EmployeePanel from '../components/EmployeePanel'
import HolidayForm from '../components/HolidayForm'
import Icon from '../components/Icon'
import LeaveForm from '../components/LeaveForm'
import Status from '../components/Status'
import { TODAY } from '../data/hrmData'
import { addMonths, eventKinds, getEvents, layoutWeek, monthWeeks } from '../lib/calendar'
import { addDays, isWeekend, longDate, monthName, parseDay, plural, weekdayName } from '../lib/format'
import { useHrm } from '../lib/store'

const ROWS = 3 // events shown per day before "+2"
const steps = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 }

export default function Calendar() {
  const data = useHrm()
  const [day, setDay] = useState(TODAY) // the month on show is the one this day is in
  const [hidden, setHidden] = useState([])
  const [selected, setSelected] = useState(null)
  const [requesting, setRequesting] = useState(false)
  const [holiday, setHoliday] = useState(null) // { edit } while the holiday form is open
  const grid = useRef(null)

  const month = day.slice(0, 7)
  const weeks = useMemo(() => monthWeeks(month), [month])
  const events = useMemo(
    () => getEvents(data, weeks[0][0], weeks.at(-1)[6]).filter((event) => !hidden.includes(event.kind)),
    [data, weeks, hidden],
  )
  const onDay = (iso) => events.filter((event) => event.from <= iso && event.to >= iso)
  const agenda = onDay(day)
  const holidays = events.filter((event) => event.kind === 'holiday')

  function handleKey(event) {
    const next = event.key in steps ? addDays(day, steps[event.key])
      : event.key === 'PageUp' ? addMonths(day, -1)
      : event.key === 'PageDown' ? addMonths(day, 1) : null
    if (!next) return
    event.preventDefault()
    flushSync(() => setDay(next)) // the new day may be in a month that isn't drawn yet
    grid.current.querySelector(`[data-day="${next}"]`).focus()
  }

  const toggle = (kind) => setHidden((current) => (current.includes(kind) ? current.filter((id) => id !== kind) : [...current, kind]))

  return (
    <>
      <header className="page-header">
        <h1>Calendar</h1>
        <button type="button" className="button button-primary" onClick={() => setRequesting(true)}>Request leave</button>
      </header>
      <div className="board">
        <section className="card">
          <header className="section-header">
            <h2 className="month-name" aria-live="polite">{monthName(day)}</h2>
            <div className="month-nav">
              <button type="button" className="button" onClick={() => setDay(TODAY)}>Today</button>
              <button type="button" className="icon-button" aria-label="Previous month" onClick={() => setDay(addMonths(day, -1))}><Icon name="left" /></button>
              <button type="button" className="icon-button" aria-label="Next month" onClick={() => setDay(addMonths(day, 1))}><Icon name="right" /></button>
            </div>
          </header>
          <div className="chips" role="group" aria-label="Show on the calendar">
            {eventKinds.map((kind) => (
              <button key={kind.id} type="button" className="chip" aria-pressed={!hidden.includes(kind.id)} onClick={() => toggle(kind.id)}>
                <span className={`key event-${kind.id}`} />{kind.label}
              </button>
            ))}
          </div>
          <div ref={grid} className="month" role="group" aria-label={`${monthName(day)}. Use the arrow keys to move between days.`} onKeyDown={handleKey}>
            <div className="week-head" aria-hidden="true">{weeks[0].map((iso) => <span key={iso}>{weekdayName(iso)}</span>)}</div>
            {weeks.map((week) => {
              const { bars, hidden: more } = layoutWeek(week, events, ROWS)
              return (
                <div key={week[0]} className="week">
                  {week.map((iso, index) => {
                    const off = holidays.find((event) => event.from === iso)
                    return (
                    <button
                      key={iso}
                      type="button"
                      data-day={iso}
                      className={`day${iso.slice(0, 7) === month ? '' : ' day-outside'}${isWeekend(iso) ? ' day-weekend' : ''}${off ? ' day-holiday' : ''}`}
                      style={{ gridColumn: index + 1 }}
                      tabIndex={iso === day ? 0 : -1}
                      aria-pressed={iso === day}
                      aria-current={iso === TODAY ? 'date' : undefined}
                      aria-label={`${longDate(iso)}, ${off ? `${off.title}, ` : ''}${plural(onDay(iso).length, 'event')}`}
                      onClick={() => setDay(iso)}
                    >
                      <span className="day-number">{parseDay(iso).getUTCDate()}</span>
                      {more[index] > 0 && <span className="day-more">+{more[index]}</span>}
                    </button>
                    )
                  })}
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
        </section>
        <section className="card" aria-labelledby="agenda-title">
          <header className="section-header agenda-header">
            <div>
              <h2 id="agenda-title">{longDate(day)}</h2>
              <p className="muted" role="status">{agenda.length === 0 ? 'Nothing planned' : plural(agenda.length, 'event')}</p>
            </div>
            <button type="button" className="button" onClick={() => setHoliday({})}>Add holiday</button>
          </header>
          <ul className="agenda">
            {agenda.map((event) => {
              const open = event.employeeId
                ? () => setSelected({ id: event.employeeId })
                : event.holidayId && (() => setHoliday({ edit: data.holidays.find((item) => item.id === event.holidayId) }))
              const text = <><span className="agenda-title">{event.title}</span><span className="muted">{event.detail}</span></>
              return (
                <li key={event.id}>
                  <span className={`key event-${event.kind}${event.pending ? ' event-pending' : ''}`} />
                  {open
                    ? <button type="button" className="agenda-item" onClick={open}>{text}</button>
                    : <a className="agenda-item" href="#/payroll">{text}</a>}
                  {event.pending && <Status>Pending</Status>}
                </li>
              )
            })}
          </ul>
        </section>
      </div>
      {selected && <EmployeePanel selected={selected} />}
      {holiday && <HolidayForm holiday={holiday.edit} date={day} onClosed={() => setHoliday(null)} />}
      {requesting && <LeaveForm from={day} onClosed={() => setRequesting(false)} />}
    </>
  )
}
