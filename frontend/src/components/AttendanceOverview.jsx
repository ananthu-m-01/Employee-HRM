import { useMemo, useState } from 'react'
import { getAttendance, periods, series } from '../data/attendance'
import { percent } from '../lib/format'
import AttendanceChart from './AttendanceChart'
import Segmented from './Segmented'

export default function AttendanceOverview({ title }) {
  const [period, setPeriod] = useState('monthly')
  const [showTable, setShowTable] = useState(false)
  const { points, average, range } = useMemo(() => getAttendance(period), [period])

  return (
    <>
      <header className="section-header">
        <h2>{title}</h2>
        <Segmented label="Attendance period" options={periods} value={period} onChange={setPeriod} />
      </header>
      <div className="figures">
        <dl>
          {series.map((line) => (
            <div key={line.id}>
              <dt><span className={`key line-${line.tone}`} />{line.label}</dt>
              <dd>{percent(average[line.id], 1)}</dd>
            </div>
          ))}
        </dl>
        <p className="muted">
          Average, {range}
          <button type="button" className="link" onClick={() => setShowTable(!showTable)}>{showTable ? 'Show chart' : 'Show table'}</button>
        </p>
      </div>
      {showTable ? (
        <div className="chart-table" tabIndex={0} role="region" aria-label="Attendance table">
          <table>
            <thead><tr><th>Period</th>{series.map((line) => <th key={line.id} className="numeric">{line.label}</th>)}</tr></thead>
            <tbody>
              {points.map((point) => (
                <tr key={point.key}>
                  <td>{point.title}</td>
                  {series.map((line) => <td key={line.id} className="numeric">{percent(point[line.id], 1)}</td>)}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <AttendanceChart key={period} points={points} range={range} />
      )}
    </>
  )
}
