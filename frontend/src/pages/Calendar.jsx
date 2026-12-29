import { useMemo, useState } from 'react'
import EmployeePanel from '../components/EmployeePanel'
import HolidayForm from '../components/HolidayForm'
import HolidayList from '../components/HolidayList'
import LeaveForm from '../components/LeaveForm'
import Month, { MonthHeader } from '../components/Month'
import ShowMore from '../components/ShowMore'
import Status from '../components/Status'
import { TODAY } from '../data/hrmData'
import { eventKinds, getEvents, groupHolidays, layoutWeek, momentDetail, momentKind, momentsOf, monthWeeks } from '../lib/calendar'
import { longDate, plural } from '../lib/format'
import { useSession } from '../lib/session'
import { useHrm } from '../lib/store'
import { useLimit, useRemote } from '../lib/useRemote'

const ROWS = 3 // events shown per day before "+2"

export default function Calendar() {
  const { requests, holidays: savedHolidays } = useHrm()
  const { country } = useSession().account
  const limited = Boolean(country) // holidays are for HR who cover every country
  const [day, setDay] = useState(TODAY) // the month on show is the one this day is in
  const [hidden, setHidden] = useState([])
  const [selected, setSelected] = useState(null)
  const [requesting, setRequesting] = useState(false)
  const [holiday, setHoliday] = useState(null) // { edit } while the holiday form is open

  const month = day.slice(0, 7)
  const weeks = useMemo(() => monthWeeks(month), [month])
  const { data: people = [], error } = useRemote(`calendar?from=${weeks[0][0]}&to=${weeks.at(-1)[6]}`)
  const events = useMemo(
    () => getEvents({ people, requests, holidays: savedHolidays.filter((item) => !item.country) }, weeks[0][0], weeks.at(-1)[6]).filter((event) => !hidden.includes(event.kind)),
    [people, requests, savedHolidays, weeks, hidden],
  )
  const onDay = (iso) => events.filter((event) => event.from <= iso && event.to >= iso)
  const count = (list) => list.reduce((sum, event) => sum + (event.count ?? 1), 0)
  // One country's own holidays get a line of their own under the rest, so they never push anything out.
  const abroad = useMemo(
    () => (hidden.includes('holiday') ? [] : groupHolidays(savedHolidays.filter((item) => item.country), weeks[0][0], weeks.at(-1)[6])),
    [savedHolidays, weeks, hidden],
  )
  const abroadOn = (iso) => abroad.filter((group) => group.day === iso)
  const abroadLabel = ([first, ...others]) => (others.length > 0 ? `${others.length + 1} holidays` : limited || first.countries.length > 1 ? first.name : `${first.name}, ${first.countries[0]}`)
  function layout(week) {
    const placed = layoutWeek(week, events, ROWS)
    const extra = week.flatMap((iso, index) => {
      const groups = abroadOn(iso)
      return groups.length === 0 ? [] : [{ event: { id: `abroad-${iso}`, kind: 'holiday', label: abroadLabel(groups) }, first: index, last: index, row: ROWS, startsHere: true, endsHere: true }]
    })
    return { ...placed, bars: [...placed.bars, ...extra] }
  }
  const agenda = onDay(day).filter((event) => !event.count)
  const holidays = events.filter((event) => event.kind === 'holiday')
  // The people on the chosen day, by name.
  const peopleCount = count(onDay(day)) - agenda.length
  const types = momentsOf(eventKinds.map((kind) => kind.id).filter((kind) => !hidden.includes(kind))).join(',')
  const [limit, showMore] = useLimit(`${day} ${types}`)
  const list = useRemote(peopleCount > 0 ? `calendar/${day}?types=${types}&limit=${limit}` : null, { keep: true })
  const named = list.path?.startsWith(`calendar/${day}?`) ? list.data ?? [] : [] // never another day's
  const entries = [...agenda, ...abroadOn(day).map(({ id, name, countries, items }) => ({
    id, kind: 'holiday', title: name, detail: `Public holiday, ${countries.join(', ')}`, items,
  })), ...(peopleCount > 0 ? named : []).map((entry) => ({
    id: `${entry.type}-${entry.employeeId}`, kind: momentKind(entry.type), employeeId: entry.employeeId, title: entry.name, detail: momentDetail(entry, day),
  }))]
  const total = agenda.length + peopleCount + abroadOn(day).length

  const toggle = (kind) => setHidden((current) => (current.includes(kind) ? current.filter((id) => id !== kind) : [...current, kind]))

  return (
    <>
      <header className="page-header">
        <h1>Calendar</h1>
        <button type="button" className="button button-primary" onClick={() => setRequesting(true)}>Request leave</button>
      </header>
      <div className="board">
        <div className="calendar-main">
          <section className="card">
            <MonthHeader day={day} onDay={setDay} />
            <div className="chips" role="group" aria-label="Show on the calendar">
              {eventKinds.map((kind) => (
                <button key={kind.id} type="button" className="chip" aria-pressed={!hidden.includes(kind.id)} onClick={() => toggle(kind.id)}>
                  <span className={`key event-${kind.id}`} />{kind.label}
                </button>
              ))}
            </div>
            <Month
              day={day}
              onDay={setDay}
              weeks={weeks}
              layout={layout}
              describe={(iso) => [...holidays.filter((event) => event.from === iso).map((event) => event.title), plural(count(onDay(iso)) + abroadOn(iso).length, 'event')].join(', ')}
              isOff={(iso) => holidays.some((event) => event.from === iso) || (limited && abroadOn(iso).length > 0)}
            />
          </section>
          <HolidayList holidays={savedHolidays} day={day} country={country ?? undefined} onOpen={limited ? undefined : (edit) => setHoliday({ edit })} />
        </div>
        <section className="card" aria-labelledby="agenda-title">
          <header className="section-header agenda-header">
            <div>
              <h2 id="agenda-title">{longDate(day)}</h2>
              <p className="muted" role="status">{error ?? (total === 0 ? 'Nothing planned' : plural(total, 'event'))}</p>
            </div>
            {!limited && <button type="button" className="button" onClick={() => setHoliday({})}>Add holiday</button>}
          </header>
          <ul className="agenda">
            {entries.map((event) => {
              const open = event.employeeId
                ? () => setSelected({ id: event.employeeId })
                : event.holidayId && !limited && (() => setHoliday({ edit: savedHolidays.find((item) => item.id === event.holidayId) }))
                  || event.items?.length === 1 && !limited && (() => setHoliday({ edit: event.items[0] }))
              const text = <><span className="agenda-title">{event.title}</span><span className="muted">{event.detail}</span></>
              return (
                <li key={event.id}>
                  <span className={`key event-${event.kind}${event.pending ? ' event-pending' : ''}`} />
                  {open
                    ? <button type="button" className="agenda-item" onClick={open}>{text}</button>
                    : event.holidayId || event.items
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
