import { useMemo, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import EmployeePanel from '../components/EmployeePanel'
import HolidayForm from '../components/HolidayForm'
import Icon from '../components/Icon'
import LeaveForm from '../components/LeaveForm'
import ShowMore from '../components/ShowMore'
import Status from '../components/Status'
import { TODAY } from '../data/hrmData'
import { eventKinds, getEvents, layoutWeek, momentDetail, momentKind, momentsOf, monthWeeks } from '../lib/calendar'
import { addDays, addMonths, isWeekend, longDate, monthName, parseDay, plural, weekdayName } from '../lib/format'
import { useSession } from '../lib/session'
import { useHrm } from '../lib/store'
import { useLimit, useRemote } from '../lib/useRemote'

const ROWS = 3 // events shown per day before "+2"
const steps = { ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7 }

export default function Calendar() {
  const { requests, holidays: savedHolidays } = useHrm()
  const limited = Boolean(useSession().account.country) // holidays are for HR who cover every country
  const [day, setDay] = useState(TODAY) // the month on show is the one this day is in
  const [hidden, setHidden] = useState([])
  const [selected, setSelected] = useState(null)
  const [requesting, setRequesting] = useState(false)
  const [holiday, setHoliday] = useState(null) // { edit } while the holiday form is open
  const grid = useRef(null)

  const month = day.slice(0, 7)
  const weeks = useMemo(() => monthWeeks(month), [month])
  const { data: people = [], error } = useRemote(`calendar?from=${weeks[0][0]}&to=${weeks.at(-1)[6]}`)
  const events = useMemo(
    () => getEvents({ people, requests, holidays: savedHolidays }, weeks[0][0], weeks.at(-1)[6]).filter((event) => !hidden.includes(event.kind)),
    [people, requests, savedHolidays, weeks, hidden],
  )
  const onDay = (iso) => events.filter((event) => event.from <= iso && event.to >= iso)
  const count = (list) => list.reduce((sum, event) => sum + (event.count ?? 1), 0)
  const agenda = onDay(day).filter((event) => !event.count)
  const holidays = events.filter((event) => event.kind === 'holiday')
  // The people on the chosen day, by name.
  const peopleCount = count(onDay(day)) - agenda.length
  const types = momentsOf(eventKinds.map((kind) => kind.id).filter((kind) => !hidden.includes(kind))).join(',')
  const [limit, showMore] = useLimit(`${day} ${types}`)
  const list = useRemote(peopleCount > 0 ? `calendar/${day}?types=${types}&limit=${limit}` : null, { keep: true })
  const named = list.path?.startsWith(`calendar/${day}?`) ? list.data ?? [] : [] // never another day's
  const entries = [...agenda, ...(peopleCount > 0 ? named : []).map((entry) => ({
    id: `${entry.type}-${entry.employeeId}`, kind: momentKind(entry.type), employeeId: entry.employeeId, title: entry.name, detail: momentDetail(entry, day),
  }))]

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
                      aria-label={`${longDate(iso)}, ${off ? `${off.title}, ` : ''}${plural(count(onDay(iso)), 'event')}`}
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
              <p className="muted" role="status">{error ?? (agenda.length + peopleCount === 0 ? 'Nothing planned' : plural(agenda.length + peopleCount, 'event'))}</p>
            </div>
            {!limited && <button type="button" className="button" onClick={() => setHoliday({})}>Add holiday</button>}
          </header>
          <ul className="agenda">
            {entries.map((event) => {
              const open = event.employeeId
                ? () => setSelected({ id: event.employeeId })
                : event.holidayId && !limited && (() => setHoliday({ edit: savedHolidays.find((item) => item.id === event.holidayId) }))
              const text = <><span className="agenda-title">{event.title}</span><span className="muted">{event.detail}</span></>
              return (
                <li key={event.id}>
                  <span className={`key event-${event.kind}${event.pending ? ' event-pending' : ''}`} />
                  {open
                    ? <button type="button" className="agenda-item" onClick={open}>{text}</button>
                    : event.holidayId
                      ? <span className="agenda-item">{text}</span>
                      : <a className="agenda-item" href="#/payroll">{text}</a>}
                  {event.pending && <Status>Pending</Status>}
                </li>
              )
            })}
          </ul>
          {named.length > 0 && <ShowMore shown={named.length} total={peopleCount} onMore={showMore} />}
        </section>
      </div>
      {selected && <EmployeePanel selected={selected} />}
      {holiday && <HolidayForm holiday={holiday.edit} date={day} onClosed={() => setHoliday(null)} />}
      {requesting && <LeaveForm from={day} onClosed={() => setRequesting(false)} />}
    </>
  )
}
