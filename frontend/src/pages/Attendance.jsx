import AttendanceOverview from '../components/AttendanceOverview'
import AttendanceTable from '../components/AttendanceTable'
import { getAbsencePattern } from '../data/attendance'
import { months } from '../data/hrmData'
import { percent } from '../lib/format'

const pattern = getAbsencePattern(2026)
const rates = pattern.flatMap((row) => row.rates)
const min = Math.min(...rates)
const max = Math.max(...rates)
// Capped at 45% so the figure in each cell stays readable on its tint.
const strength = (rate) => `${Math.round(4 + ((rate - min) / (max - min)) * 41)}%`

export default function Attendance() {
  return (
    <>
      <header className="page-header"><h1>Attendance</h1></header>
      <section className="card"><AttendanceOverview title="Rates over time" /></section>
      <section className="card" aria-labelledby="absence">
        <header className="section-header">
          <h2 id="absence">Absence by weekday, 2026</h2>
          <p className="scale muted">{percent(min, 1)}<span className="scale-bar" />{percent(max, 1)}</p>
        </header>
        <div className="scroller" tabIndex={0} role="region" aria-label="Absence by weekday and month">
          <table className="heatmap">
            <thead><tr><td />{months.map((month) => <th key={month} scope="col">{month}</th>)}</tr></thead>
            <tbody>
              {pattern.map((row) => (
                <tr key={row.weekday}>
                  <th scope="row">{row.weekday}</th>
                  {row.rates.map((rate, index) => <td key={months[index]} style={{ '--strength': strength(rate) }}>{percent(rate, 1)}</td>)}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
      <AttendanceTable />
    </>
  )
}
