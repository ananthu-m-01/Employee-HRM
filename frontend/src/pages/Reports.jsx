import { useMemo, useState } from 'react'
import { Options } from '../components/Field'
import Icon from '../components/Icon'
import Status from '../components/Status'
import { departments, TODAY } from '../data/hrmData'
import { reportFile, reportPeriods, reports, runReport } from '../data/reports'
import { downloadCsv } from '../lib/csv'
import { longDate, money, number, plural } from '../lib/format'
import { useHrm } from '../lib/store'
import { notify } from '../lib/toast'

const show = {
  date: longDate,
  money,
  number,
  status: (value) => <Status>{value}</Status>,
}
const isNumber = (column) => column.type === 'number' || column.type === 'money'

export default function Reports() {
  const data = useHrm()
  const [reportId, setReportId] = useState(reports[0].id)
  const [department, setDepartment] = useState('')
  const [period, setPeriod] = useState('all')
  const report = reports.find((item) => item.id === reportId)
  const { rows, figures, breakdown } = useMemo(() => runReport(report, data, { department, period }), [report, data, department, period])
  const highest = Math.max(1, ...breakdown.map((item) => item.value))

  function save() {
    const name = [report.label, department, TODAY].filter(Boolean).join(' ').toLowerCase().replaceAll(' ', '-')
    downloadCsv(`${name}.csv`, reportFile(report, rows))
    notify(`${report.label} exported, ${plural(rows.length, 'row')}`)
  }

  return (
    <>
      <header className="page-header"><h1>Reports</h1></header>
      <div className="report-list" role="group" aria-label="Choose a report">
        {reports.map((item) => (
          <button key={item.id} type="button" className="card report-choice" aria-pressed={item.id === reportId} onClick={() => setReportId(item.id)}>
            <Icon name={item.icon} size={20} />
            <span><strong>{item.label}</strong><span className="muted">{item.note}</span></span>
          </button>
        ))}
      </div>
      <div className="board">
        <section className="card" aria-labelledby="report-title">
          <header className="section-header">
            <h2 id="report-title">{report.label}</h2>
            <div className="report-tools">
              {report.dated && (
                <select aria-label="Dates" value={period} onChange={(event) => setPeriod(event.target.value)}>
                  {reportPeriods.map((item) => <option key={item.id} value={item.id}>{item.label}</option>)}
                </select>
              )}
              <select aria-label="Department" value={department} onChange={(event) => setDepartment(event.target.value)}>
                <option value="">All departments</option>
                <Options items={departments} />
              </select>
              <button type="button" className="button button-primary" disabled={rows.length === 0} onClick={save}>Export CSV</button>
            </div>
          </header>
          {rows.length === 0 ? (
            <div className="empty">
              <h2>Nothing to report</h2>
              <p className="muted">Nothing matches these filters.</p>
              <button type="button" className="button" onClick={() => { setDepartment(''); setPeriod('all') }}>Clear filters</button>
            </div>
          ) : (
            <div className="scroller report-table" tabIndex={0} role="region" aria-label={`${report.label} preview`}>
              <table>
                <thead><tr>{report.columns.map((column) => <th key={column.id} className={isNumber(column) ? 'numeric' : undefined}>{column.label}</th>)}</tr></thead>
                <tbody>
                  {rows.map((row) => (
                    <tr key={row.id}>
                      {report.columns.map((column) => {
                        const value = row[column.id]
                        const empty = value === undefined || value === ''
                        return <td key={column.id} className={isNumber(column) ? 'numeric' : undefined}>{empty ? '–' : (show[column.type]?.(value) ?? value)}</td>
                      })}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
        <section className="card report-summary">
          <h2>Summary</h2>
          <dl className="details" role="status">
            {figures.map(([label, value]) => <div key={label}><dt>{label}</dt><dd><strong>{value}</strong></dd></div>)}
          </dl>
          {breakdown.length > 0 && (
            <>
              <h3>{report.measure.label}</h3>
              <ul className="bars" key={reportId}>
                {breakdown.map((item) => (
                  <li key={item.name}>
                    <span>{item.name}</span>
                    <strong>{report.measure.format(item.value)}</strong>
                    <span className="bar-track"><span className="fill-1" style={{ width: `${(item.value / highest) * 100}%` }} /></span>
                  </li>
                ))}
              </ul>
            </>
          )}
        </section>
      </div>
    </>
  )
}
