import { useState } from 'react'
import { countries } from '../data/holidays'
import { groupHolidays } from '../lib/calendar'
import { monthName, shortDate, weekdayName } from '../lib/format'
import { holidaysIn } from '../lib/leaveRules'

// The public holidays in one country for the year `day` is in. Without a `country`, HR can
// choose one, or see every country's for that month. `onOpen` lets them edit a holiday.
export default function HolidayList({ holidays, day, country: fixed, onOpen }) {
  const [chosen, setChosen] = useState('')
  const country = fixed ?? chosen
  const year = day.slice(0, 4)
  const month = day.slice(0, 7)
  const groups = country
    ? groupHolidays(holidaysIn(holidays, country), `${year}-01-01`, `${year}-12-31`)
    : groupHolidays(holidays, `${month}-01`, `${month}-31`)
  const listed = !country || groups.some((group) => group.countries.length > 0)

  return (
    <section className="card" aria-labelledby="holidays-title">
      <header className="section-header">
        <h2 id="holidays-title">Public holidays{country ? ` in ${country}, ${year}` : `, ${monthName(day)}`}</h2>
        {fixed === undefined && (
          <select aria-label="Country" value={chosen} onChange={(event) => setChosen(event.target.value)}>
            <option value="">All countries</option>
            {countries.map((name) => <option key={name}>{name}</option>)}
          </select>
        )}
      </header>
      {!listed && <p className="muted holiday-note">{country}’s own holidays for {year} haven’t been added yet.</p>}
      {groups.length === 0 ? <p className="muted holiday-note">No public holidays this month.</p> : (
        <ul className="holiday-list">
          {groups.map(({ id, day: date, name, countries: where, items }) => {
            const text = <><span className="agenda-title">{name}</span>{!country && <span className="muted">{where.join(', ') || 'Everywhere'}</span>}</>
            return (
              <li key={id}>
                <span className="holiday-date"><strong>{shortDate(date)}</strong><span className="muted">{weekdayName(date)}</span></span>
                {onOpen && items.length === 1
                  ? <button type="button" className="agenda-item" onClick={() => onOpen(items[0])}>{text}</button>
                  : <span className="agenda-item">{text}</span>}
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}
