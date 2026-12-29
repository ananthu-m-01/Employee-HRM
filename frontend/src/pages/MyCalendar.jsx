import { useMemo, useState } from 'react'
import HolidayList from '../components/HolidayList'
import Month, { MonthHeader } from '../components/Month'
import { TODAY } from '../data/hrmData'
import { groupHolidays, layoutWeek, monthWeeks } from '../lib/calendar'
import { countryOf, isWeekend, longDate } from '../lib/format'
import { useHrm } from '../lib/store'

const WEEK_OFF = 'Week off'

// For employees: the dates, their weekends and their country's public holidays, and nothing about other people.
export default function MyCalendar() {
  const { me, holidays } = useHrm()
  const [day, setDay] = useState(TODAY)
  const month = day.slice(0, 7)
  const weeks = useMemo(() => monthWeeks(month), [month])
  const events = useMemo(() => [
    ...groupHolidays(holidays, weeks[0][0], weeks.at(-1)[6]).map(({ id, day: date, name }) => ({ id, kind: 'holiday', label: name, detail: 'Public holiday', from: date, to: date })),
    ...weeks.flat().filter(isWeekend).map((date) => ({ id: `off-${date}`, kind: 'weekoff', label: WEEK_OFF, detail: 'Weekend', from: date, to: date })),
  ], [holidays, weeks])
  const onDay = (iso) => events.filter((event) => event.from === iso)
  const today = onDay(day)

  return (
    <>
      <header className="page-header"><h1>Calendar</h1></header>
      <div className="board">
        <section className="card">
          <MonthHeader day={day} onDay={setDay} />
          <ul className="legend calendar-legend">
            <li><span className="key event-holiday" />Public holiday</li>
            <li><span className="key event-weekoff" />{WEEK_OFF}</li>
          </ul>
          <Month
            day={day}
            onDay={setDay}
            weeks={weeks}
            layout={(week) => layoutWeek(week, events, 3)}
            describe={(iso) => onDay(iso).map((event) => event.label).join(', ') || 'working day'}
            isOff={(iso) => onDay(iso).some((event) => event.kind === 'holiday')}
          />
        </section>
        <section className="card" aria-labelledby="agenda-title">
          <header className="section-header agenda-header">
            <div>
              <h2 id="agenda-title">{longDate(day)}</h2>
              <p className="muted" role="status">{today.length > 0 ? 'Day off' : 'Working day'}</p>
            </div>
          </header>
          <ul className="agenda">
            {today.map((event) => (
              <li key={event.id}>
                <span className={`key event-${event.kind}`} />
                <span className="agenda-item"><span className="agenda-title">{event.label}</span><span className="muted">{event.detail}</span></span>
              </li>
            ))}
          </ul>
        </section>
      </div>
      <HolidayList holidays={holidays} day={day} country={countryOf(me.location)} />
    </>
  )
}
